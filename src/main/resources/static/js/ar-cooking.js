// AR Cooking page: camera-backed overlay AR with three activity modes -
// ingredient Cards, a guided camera Ingredient Hunt game and an interactive
// 3D Hologram carousel - plus live detection labels and a cooking mode.
// Everything is an honest screen overlay (no spatial tracking).
(function () {
    const video = document.getElementById('ar-video');
    const stage = document.querySelector('.ar-stage');
    const labelsEl = document.getElementById('live-labels');
    const cardsEl = document.getElementById('ar-cards');
    const progressEl = document.getElementById('ar-progress');
    const progressText = document.getElementById('ar-progress-text');
    const dishNameEl = document.getElementById('ar-dish-name');
    const startCookingBtn = document.getElementById('btn-start-cooking');
    const skipBtn = document.getElementById('btn-skip-cooking');
    const cookingOverlay = document.getElementById('cooking-overlay');
    const reticleEl = document.getElementById('hunt-reticle');
    const threeCanvas = document.getElementById('three-canvas');

    const state = {
        id: sraQueryParam('id'),
        cardRows: [],
        steps: [],
        stepIndex: 0,
        timerInterval: null,
        remaining: 0,
        stepDuration: 0,
        running: false,
        mode: 'cards',
        cameraOn: false,
        hunt: { queue: [], index: 0, loop: null, verifying: false, done: false },
        three: null
    };

    if (!state.id) {
        dishNameEl.textContent = 'No recipe selected';
        cardsEl.innerHTML = '<div class="alert alert-warning small">Open a recipe from the recipe details page first.</div>';
        startCookingBtn.disabled = true;
        skipBtn.disabled = true;
        return;
    }

    init();

    async function init() {
        try {
            const [detail, ingredients, steps] = await Promise.all([
                sraApi('/api/recipes/' + state.id),
                sraApi('/api/recipes/' + state.id + '/ingredients'),
                sraApi('/api/recipes/' + state.id + '/steps')
            ]);
            dishNameEl.textContent = detail.name;
            state.steps = steps;
            state.cardRows = ingredients.map(function (ing) {
                if (ing.optional) {
                    return { ing: ing, mandatory: false, added: false };
                }
                const available = sraAvailableNames().includes(ing.name.toLowerCase());
                return { ing: ing, mandatory: true, available: available, added: false };
            });
        } catch (e) {
            dishNameEl.textContent = 'Could not load recipe';
            cardsEl.innerHTML = '<div class="alert alert-danger small">' + e.message + '</div>';
            startCookingBtn.disabled = true;
            skipBtn.disabled = true;
            return;
        }

        renderCards();
        bindModeTabs();
        startBackgroundCamera();
        startLiveDetection();
        initThree();
        bindHuntControls();
        bindCookingControls();
        setMode('cards');
    }

    // ---------- Mode switching ----------
    function bindModeTabs() {
        document.querySelectorAll('.ar-tab').forEach(function (tab) {
            tab.addEventListener('click', function () { setMode(tab.dataset.mode); });
        });
    }

    function setMode(mode) {
        state.mode = mode;
        stage.dataset.mode = mode;
        document.querySelectorAll('.ar-tab').forEach(function (tab) {
            tab.classList.toggle('active', tab.dataset.mode === mode);
        });
        document.getElementById('ar-panel').classList.toggle('d-none', mode !== 'cards');
        document.getElementById('hunt-panel').classList.toggle('d-none', mode !== 'hunt');
        document.getElementById('holo-hint').classList.toggle('d-none', mode !== 'holo');
        reticleEl.classList.toggle('d-none', mode !== 'hunt' || !state.cameraOn);
        if (mode !== 'hunt') stopHuntLoop();
        if (mode === 'cards') buildAmbient();
        if (mode === 'holo') buildCarousel();
        if (mode === 'hunt') {
            labelsEl.innerHTML = '';
            startHunt();
        }
    }

    // ---------- Ingredient cards ----------
    function statusLabel(row) {
        if (!row.mandatory) return row.added ? 'Optional - added' : 'Optional';
        if (row.available) return 'Available';
        return row.added ? 'Marked as added' : 'Need to Add';
    }

    function statusClass(row) {
        if (!row.mandatory) return row.added ? 'status-added' : 'status-optional';
        if (row.available) return 'status-available';
        return row.added ? 'status-added' : 'status-needed';
    }

    function renderCards() {
        cardsEl.innerHTML = '';
        state.cardRows.forEach(function (row) {
            const card = document.createElement('div');
            card.className = 'ar-card';
            card.innerHTML =
                '<span class="ing-emoji" style="font-size:1.4rem"></span>' +
                '<div><div class="fw-semibold" style="font-size:.92rem"></div>' +
                '<div class="status-text"></div></div>' +
                '<span class="qty"></span>';
            card.addEventListener('click', function () {
                toggleRow(row);
            });
            paintCard(row, card);
            cardsEl.appendChild(card);
            row.el = card;
        });
        updateProgress();
    }

    function toggleRow(row) {
        row.added = !row.added;
        if (row.el) paintCard(row, row.el);
        updateProgress();
        if (state.mode === 'holo') repaintTile(row);
        if (row.added) sraPlayFoundJingle();
    }

    function paintCard(row, card) {
        card.classList.remove('status-available', 'status-needed', 'status-optional', 'status-added');
        card.classList.add(statusClass(row));
        card.querySelector('.ing-emoji').textContent = sraEmoji(row.ing.name);
        card.querySelector('.fw-semibold').textContent = row.ing.name;
        card.querySelector('.status-text').textContent = statusLabel(row);
        card.querySelector('.qty').textContent =
            row.ing.quantity + ' ' + (row.ing.unit === '-' ? '' : row.ing.unit);
    }

    function updateProgress() {
        const mandatoryRows = state.cardRows.filter(function (r) { return r.mandatory; });
        const total = mandatoryRows.length;
        const collected = mandatoryRows.filter(function (r) {
            return r.available || r.added;
        }).length;
        const pct = total ? Math.round(100 * collected / total) : 0;
        progressEl.style.width = pct + '%';
        progressText.textContent = 'Collected ' + collected + ' of ' + total + ' required ingredients';
        startCookingBtn.disabled = collected < total;
    }

    // ---------- Background camera ----------
    async function startBackgroundCamera() {
        try {
            const stream = await sraStartCamera(video);
            state.cameraOn = true;
            if (state.mode === 'hunt') reticleEl.classList.remove('d-none');
            window.addEventListener('pagehide', function () { sraStopCamera(stream); });
        } catch (err) {
            const banner = document.getElementById('ar-banner');
            banner.innerHTML = '<strong>Camera unavailable:</strong> ' + sraCameraErrorText(err) +
                ' AR cards, hunt (manual confirm) and holograms still work.';
        }
    }

    // ---------- Live detection labels over the camera view ----------
    async function startLiveDetection() {
        const model = await sraLoadModel();
        if (!model) return;
        setInterval(async function () {
            if (!video.videoWidth) return;
            let predictions = [];
            try {
                predictions = await model.detect(video, 4, 0.5);
            } catch (e) {
                return;
            }
            labelsEl.innerHTML = '';
            predictions.slice(0, 3).forEach(function (p) {
                const rect = stage.getBoundingClientRect();
                const scale = Math.max(rect.width / video.videoWidth, rect.height / video.videoHeight);
                const dispW = video.videoWidth * scale;
                const dispH = video.videoHeight * scale;
                const offX = (rect.width - dispW) / 2;
                const offY = (rect.height - dispH) / 2;
                const bbox = p.bbox;
                const cx = offX + (bbox[0] + bbox[2] / 2) * scale;
                const cy = offY + (bbox[1] + bbox[3] / 2) * scale;

                const label = document.createElement('div');
                label.className = 'ar-live-label';
                label.style.left = Math.max(30, Math.min(rect.width - 30, cx)) + 'px';
                label.style.top = Math.max(14, Math.min(rect.height - 14, cy)) + 'px';
                const supported = SRA_COCO_MAP[p.class];
                label.textContent = supported
                    ? supported + ' - detected'
                    : p.class + ' (not a supported vegetable)';
                labelsEl.appendChild(label);
            });
        }, 900);
    }

    // ---------- Ingredient Hunt ----------
    function isAiVerifiable(row) {
        return SRA_CLIP_LABELS.indexOf(row.ing.name.toLowerCase()) !== -1;
    }

    function huntStatusEl() { return document.getElementById('hunt-status'); }

    function setHuntStatus(text) {
        huntStatusEl().textContent = text;
    }

    function bindHuntControls() {
        document.getElementById('btn-hunt-found').addEventListener('click', function () {
            huntAdvance(true);
        });
        document.getElementById('btn-hunt-skip').addEventListener('click', function () {
            huntAdvance(false);
        });
    }

    function startHunt() {
        if (!state.hunt.queue.length) {
            state.hunt.queue = state.cardRows.filter(function (r) { return r.mandatory; });
        }
        updateHuntProgress();
        showHuntTarget();
        if (!state.hunt.loop && state.hunt.index < state.hunt.queue.length) {
            state.hunt.loop = setInterval(huntAutoCheck, 2800);
        }
    }

    function stopHuntLoop() {
        if (state.hunt.loop) { clearInterval(state.hunt.loop); state.hunt.loop = null; }
    }

    function updateHuntProgress() {
        const total = state.hunt.queue.length;
        const pct = total ? Math.round(100 * state.hunt.index / total) : 0;
        document.getElementById('hunt-progress').style.width = pct + '%';
        document.getElementById('hunt-progress-text').textContent =
            state.hunt.index + ' of ' + total + ' found';
    }

    function showHuntTarget() {
        const queue = state.hunt.queue;
        if (state.hunt.index >= queue.length) {
            setHuntStatus('All required ingredients found! 🎉');
            if (!state.hunt.done) {
                state.hunt.done = true;
                stopHuntLoop();
                celebrate();
            }
            return;
        }
        const row = queue[state.hunt.index];
        document.getElementById('hunt-emoji').textContent = sraEmoji(row.ing.name);
        document.getElementById('hunt-name').textContent = row.ing.name;
        document.getElementById('hunt-qty').textContent =
            row.ing.quantity + ' ' + (row.ing.unit === '-' ? '' : row.ing.unit);
        if (!state.cameraOn) {
            setHuntStatus('Camera is off - press "Mark as found" to confirm this ingredient.');
        } else if (isAiVerifiable(row)) {
            setHuntStatus('Hold ' + row.ing.name + ' inside the frame - AI is verifying...');
        } else {
            setHuntStatus('Pantry item: show it, then press "Mark as found" (AI recognizes vegetables only).');
        }
    }

    async function huntAutoCheck() {
        if (state.mode !== 'hunt' || !state.cameraOn || state.hunt.verifying) return;
        const row = state.hunt.queue[state.hunt.index];
        if (!row || !isAiVerifiable(row)) return;
        state.hunt.verifying = true;
        try {
            let source = null;
            if (document.getElementById('hunt-deep').checked) {
                if (!sraClipReady()) {
                    setHuntStatus('Downloading deep AI model (CLIP, ~90 MB, one time)...');
                    await sraLoadClip(function (p) {
                        if (p.status === 'progress' && p.progress) {
                            setHuntStatus('Downloading deep AI model: ' + Math.round(p.progress) + '%');
                        }
                    });
                    setHuntStatus('Deep AI ready - verifying ' + row.ing.name + '...');
                }
                const candidates = await sraClipSuggest(video);
                if (candidates.length) {
                    const top = candidates[0];
                    if (top.name.toLowerCase() === row.ing.name.toLowerCase() && top.confidence >= 0.35) {
                        source = 'CLIP ' + Math.round(top.confidence * 100) + '%';
                    } else {
                        setHuntStatus('Not a match yet - best guess: ' + top.name +
                            ' (' + Math.round(top.confidence * 100) + '%). Keep trying.');
                    }
                }
            }
            if (!source) {
                const mn = await sraMobileNetSuggest(video);
                const m = mn.find(function (s) {
                    return s.name.toLowerCase() === row.ing.name.toLowerCase();
                });
                if (m && m.strong && m.confidence >= 0.45) {
                    source = 'MobileNet ' + Math.round(m.confidence * 100) + '%';
                }
            }
            if (source) {
                row.added = true;
                if (row.el) paintCard(row, row.el);
                sraPlayFoundJingle();
                sraToast(row.ing.name + ' verified by AI (' + source + ')', 'success');
                huntAdvance(true);
            }
        } catch (e) {
            setHuntStatus('AI check failed (' + e.message + ') - press "Mark as found".');
        } finally {
            state.hunt.verifying = false;
        }
    }

    function huntAdvance(confirmed) {
        const row = state.hunt.queue[state.hunt.index];
        if (row && confirmed && !row.added) {
            row.added = true;
            if (row.el) paintCard(row, row.el);
            updateProgress();
        }
        state.hunt.index++;
        updateHuntProgress();
        showHuntTarget();
    }

    function celebrate() {
        const overlay = document.getElementById('hunt-celebrate');
        overlay.classList.remove('d-none');
        sraPlayFoundJingle();
        throwConfetti();
        document.getElementById('btn-celebrate-cook').onclick = function () {
            overlay.classList.add('d-none');
            startCooking();
        };
        document.getElementById('btn-celebrate-close').onclick = function () {
            overlay.classList.add('d-none');
        };
    }

    function throwConfetti() {
        const container = document.getElementById('confetti-container');
        container.innerHTML = '';
        const colors = ['#4caf50', '#ffb300', '#2196f3', '#e91e63', '#ff7043', '#9ccc65'];
        for (let i = 0; i < 60; i++) {
            const p = document.createElement('span');
            p.className = 'confetti';
            p.style.left = Math.random() * 100 + '%';
            p.style.background = colors[i % colors.length];
            p.style.animationDelay = (Math.random() * 0.8) + 's';
            p.style.animationDuration = (2 + Math.random() * 1.6) + 's';
            p.style.transform = 'rotate(' + Math.round(Math.random() * 360) + 'deg)';
            container.appendChild(p);
        }
    }

    // ---------- Three.js: ambient orbit + hologram carousel ----------
    function ingredientHue(name) {
        let hash = 0;
        for (let i = 0; i < name.length; i++) hash = (hash * 31 + name.charCodeAt(i)) % 360;
        return hash;
    }

    function initThree() {
        if (typeof THREE === 'undefined') return;
        let renderer;
        try {
            renderer = new THREE.WebGLRenderer({ canvas: threeCanvas, alpha: true, antialias: true });
        } catch (e) {
            return; // WebGL unavailable - the page works without the 3D layer
        }
        renderer.setPixelRatio(window.devicePixelRatio || 1);

        const scene = new THREE.Scene();
        const camera = new THREE.PerspectiveCamera(55, 1, 0.1, 100);
        camera.position.set(0, 0, 9);

        scene.add(new THREE.AmbientLight(0xffffff, 0.7));
        const light = new THREE.PointLight(0xffffff, 1.4);
        light.position.set(4, 6, 8);
        scene.add(light);

        const t = {
            renderer: renderer, scene: scene, camera: camera,
            meshes: [], clock: new THREE.Clock(),
            carouselAngle: 0, spinVelocity: 0,
            pointer: { down: false, x: 0, moved: false, total: 0 },
            raycaster: new THREE.Raycaster()
        };
        state.three = t;

        function resize() {
            const w = stage.clientWidth;
            const h = stage.clientHeight;
            renderer.setSize(w, h, false);
            camera.aspect = w / h;
            camera.updateProjectionMatrix();
        }
        resize();
        window.addEventListener('resize', resize);

        bindHoloPointerEvents(t);

        (function animate() {
            requestAnimationFrame(animate);
            const elapsed = t.clock.getElapsedTime();
            if (stage.dataset.mode === 'holo') {
                paintCarousel(t, elapsed);
            } else {
                paintAmbient(t, elapsed);
            }
            renderer.render(scene, camera);
        })();
    }

    function clearMeshes() {
        if (!state.three) return;
        state.three.meshes.forEach(function (mesh) {
            state.three.scene.remove(mesh);
            if (mesh.geometry) mesh.geometry.dispose();
            if (mesh.material) {
                if (mesh.material.map) mesh.material.map.dispose();
                mesh.material.dispose();
            }
        });
        state.three.meshes = [];
    }

    // Ambient mode: floating virtual ingredient shapes (Cards tab)
    function buildAmbient() {
        if (!state.three) return;
        clearMeshes();
        state.three.carouselAngle = 0;
        state.three.spinVelocity = 0;
        state.cardRows.forEach(function (row, index) {
            const hue = ingredientHue(row.ing.name) / 360;
            const color = new THREE.Color().setHSL(hue, 0.55, 0.55);
            const geometry = index % 3 === 0 ? new THREE.SphereGeometry(0.42, 24, 18)
                : index % 3 === 1 ? new THREE.ConeGeometry(0.36, 0.9, 20)
                    : new THREE.BoxGeometry(0.6, 0.6, 0.6);
            const material = new THREE.MeshStandardMaterial({ color: color, transparent: true, opacity: 0.75 });
            const mesh = new THREE.Mesh(geometry, material);
            mesh.userData = {
                angle: (index / Math.max(1, state.cardRows.length)) * Math.PI * 2,
                radius: 3.2 + (index % 3) * 0.5,
                speed: 0.15 + (index % 4) * 0.05,
                phase: index
            };
            state.three.scene.add(mesh);
            state.three.meshes.push(mesh);
        });
    }

    function paintAmbient(t, elapsed) {
        t.meshes.forEach(function (mesh) {
            const u = mesh.userData;
            mesh.position.set(
                Math.cos(elapsed * u.speed + u.angle) * u.radius,
                Math.sin(elapsed * (u.speed * 0.8) + u.phase) * 1.6,
                Math.sin(elapsed * u.speed + u.angle) * 1.5 - 2
            );
            mesh.rotation.x = elapsed * 0.4 + u.phase;
            mesh.rotation.y = elapsed * 0.3;
        });
    }

    // Hologram mode: draggable carousel of ingredient tiles
    function buildCarousel() {
        if (!state.three) return;
        clearMeshes();
        state.three.carouselAngle = 0;
        state.three.spinVelocity = 0;
        const rows = state.cardRows;
        rows.forEach(function (row, index) {
            const texture = new THREE.CanvasTexture(tileCanvas(row));
            const geometry = new THREE.PlaneGeometry(2.1, 2.5);
            const material = new THREE.MeshBasicMaterial({
                map: texture, transparent: true, side: THREE.DoubleSide
            });
            const mesh = new THREE.Mesh(geometry, material);
            mesh.userData = {
                row: row,
                baseAngle: (index / Math.max(1, rows.length)) * Math.PI * 2,
                wavePhase: index
            };
            state.three.scene.add(mesh);
            state.three.meshes.push(mesh);
        });
    }

    function tileCanvas(row) {
        const c = document.createElement('canvas');
        c.width = 256; c.height = 300;
        const g = c.getContext('2d');
        const border = {
            'status-available': '#4caf50', 'status-needed': '#ff9800',
            'status-optional': '#90a4ae', 'status-added': '#1b5e20'
        }[statusClass(row)];
        g.clearRect(0, 0, 256, 300);
        g.fillStyle = 'rgba(255,255,255,.94)';
        g.strokeStyle = border;
        g.lineWidth = 10;
        roundRect(g, 6, 6, 244, 288, 22);
        g.fill();
        g.stroke();
        g.fillStyle = '#111';
        g.font = '96px serif';
        g.textAlign = 'center';
        g.fillText(sraEmoji(row.ing.name), 128, 128);
        g.font = 'bold 26px sans-serif';
        g.fillStyle = '#1b5e20';
        g.fillText(row.ing.name, 128, 190, 220);
        g.font = '20px sans-serif';
        g.fillStyle = '#546e7a';
        g.fillText(row.ing.quantity + ' ' + (row.ing.unit === '-' ? '' : row.ing.unit), 128, 222, 220);
        g.font = 'bold 20px sans-serif';
        g.fillStyle = border;
        g.fillText(statusLabel(row), 128, 262, 220);
        return c;
    }

    function roundRect(g, x, y, w, h, r) {
        g.beginPath();
        g.moveTo(x + r, y);
        g.arcTo(x + w, y, x + w, y + h, r);
        g.arcTo(x + w, y + h, x, y + h, r);
        g.arcTo(x, y + h, x, y, r);
        g.arcTo(x, y, x + w, y, r);
        g.closePath();
    }

    function repaintTile(row) {
        if (!state.three) return;
        const mesh = state.three.meshes.find(function (m) {
            return m.userData.row === row;
        });
        if (!mesh) return;
        if (mesh.material.map) mesh.material.map.dispose();
        mesh.material.map = new THREE.CanvasTexture(tileCanvas(row));
        mesh.material.needsUpdate = true;
    }

    function paintCarousel(t, elapsed) {
        t.carouselAngle += t.spinVelocity;
        t.spinVelocity *= 0.94;
        const count = Math.max(1, t.meshes.length);
        t.meshes.forEach(function (mesh) {
            const u = mesh.userData;
            const angle = u.baseAngle + t.carouselAngle;
            const radius = 4.6;
            mesh.position.set(
                Math.sin(angle) * radius,
                Math.sin(elapsed * 0.8 + u.wavePhase) * 0.25,
                Math.cos(angle) * radius * -1
            );
            mesh.lookAt(t.camera.position);
            const facing = (Math.cos(angle) + 1) / 2; // 1 when front, 0 when back
            mesh.material.opacity = 0.35 + facing * 0.65;
        });
    }

    function bindHoloPointerEvents(t) {
        threeCanvas.addEventListener('pointerdown', function (e) {
            if (stage.dataset.mode !== 'holo') return;
            t.pointer.down = true;
            t.pointer.x = e.clientX;
            t.pointer.total = 0;
            t.pointer.moved = false;
            t.spinVelocity = 0;
        });
        window.addEventListener('pointermove', function (e) {
            if (!t.pointer.down) return;
            const dx = e.clientX - t.pointer.x;
            t.pointer.total += dx;
            if (Math.abs(t.pointer.total) > 6) t.pointer.moved = true;
            t.carouselAngle += dx * 0.008;
            t.spinVelocity = dx * 0.008;
            t.pointer.x = e.clientX;
        });
        window.addEventListener('pointerup', function (e) {
            if (!t.pointer.down) return;
            t.pointer.down = false;
            if (!t.pointer.moved) holoTap(t, e);
        });
    }

    function holoTap(t, e) {
        const rect = threeCanvas.getBoundingClientRect();
        const ndc = new THREE.Vector2(
            ((e.clientX - rect.left) / rect.width) * 2 - 1,
            -((e.clientY - rect.top) / rect.height) * 2 + 1
        );
        t.raycaster.setFromCamera(ndc, t.camera);
        const hits = t.raycaster.intersectObjects(t.meshes);
        if (hits.length) {
            const row = hits[0].object.userData.row;
            toggleRow(row);
            if (row.added) {
                const mesh = hits[0].object;
                mesh.scale.set(1.15, 1.15, 1.15);
                setTimeout(function () { mesh.scale.set(1, 1, 1); }, 220);
            }
        }
    }

    // ---------- Cooking mode ----------
    function bindCookingControls() {
        startCookingBtn.addEventListener('click', startCooking);
        skipBtn.addEventListener('click', startCooking);
        document.getElementById('btn-exit-ar').addEventListener('click', exitCooking);
        document.getElementById('btn-prev').addEventListener('click', function () { goStep(state.stepIndex - 1); });
        document.getElementById('btn-next').addEventListener('click', function () { goStep(state.stepIndex + 1); });
        document.getElementById('btn-timer-start').addEventListener('click', toggleTimer);
        document.getElementById('btn-timer-reset').addEventListener('click', resetTimer);
    }

    function startCooking() {
        if (!state.steps.length) {
            sraToast('This recipe has no cooking steps stored.', 'warning');
            return;
        }
        cookingOverlay.classList.remove('d-none');
        goStep(0);
    }

    function exitCooking() {
        cookingOverlay.classList.add('d-none');
        state.running = false;
        if (state.timerInterval) clearInterval(state.timerInterval);
        state.timerInterval = null;
    }

    function goStep(index) {
        if (index < 0 || index >= state.steps.length) return;
        state.stepIndex = index;
        const step = state.steps[index];

        document.getElementById('step-counter').textContent =
            'Step ' + step.stepNumber + ' of ' + state.steps.length;
        document.getElementById('step-instruction').textContent = step.instruction;
        document.getElementById('cooking-progress').style.width =
            Math.round(100 * (index + 1) / state.steps.length) + '%';
        document.getElementById('btn-prev').disabled = index === 0;
        document.getElementById('btn-next').disabled = index === state.steps.length - 1;

        state.stepDuration = step.durationSeconds > 0 ? step.durationSeconds : 0;
        state.remaining = state.stepDuration;
        stopTimer();
        paintTimer();
        if (state.remaining > 0) {
            document.getElementById('timer-hint').textContent = 'Suggested duration for this step';
            startTimer();
        } else {
            document.getElementById('timer-hint').textContent = 'No timer needed for this step';
        }
    }

    function paintTimer() {
        const el = document.getElementById('timer-display');
        el.textContent = sraFormatDuration(Math.max(0, state.remaining));
        el.classList.toggle('done', state.remaining <= 0);
        const btn = document.getElementById('btn-timer-start');
        btn.innerHTML = state.running ? '&#10074;&#10074; Pause' : '&#9654; Start Timer';
        const ring = document.getElementById('timer-ring');
        if (state.stepDuration > 0) {
            const pct = Math.max(0, Math.min(100, Math.round(100 * state.remaining / state.stepDuration)));
            ring.style.background = 'conic-gradient(var(--sra-green-500) ' + pct + '%, #dfe7e0 0)';
        } else {
            ring.style.background = '#dfe7e0';
        }
    }

    function startTimer() {
        if (state.remaining <= 0 || state.running) return;
        state.running = true;
        state.timerInterval = setInterval(function () {
            state.remaining--;
            paintTimer();
            if (state.remaining <= 0) {
                stopTimer();
                sraTimerBeep();
                document.getElementById('timer-hint').textContent = 'Time is up! Continue to the next step.';
                paintTimer();
            }
        }, 1000);
        paintTimer();
    }

    function stopTimer() {
        state.running = false;
        if (state.timerInterval) clearInterval(state.timerInterval);
        state.timerInterval = null;
    }

    function toggleTimer() {
        if (state.running) {
            stopTimer();
            paintTimer();
        } else if (state.remaining > 0) {
            document.getElementById('timer-hint').textContent = 'Suggested duration for this step';
            startTimer();
        }
    }

    function resetTimer() {
        stopTimer();
        const step = state.steps[state.stepIndex];
        state.stepDuration = step ? Math.max(0, step.durationSeconds) : 0;
        state.remaining = state.stepDuration;
        document.getElementById('timer-hint').textContent = '';
        paintTimer();
    }
})();
