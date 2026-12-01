// Vegetable Scanner page.
// Live recognition combines three on-device models:
//   1. COCO-SSD object detector  -> carrot (and broccoli -> Cauliflower hint)
//   2. MobileNet ImageNet classifier -> cauliflower, cabbage, cucumber,
//      capsicum (bell pepper), cucumber hints, orange -> Tomato hint, lemon
//   3. Optional "Deep AI Scan": CLIP zero-shot -> all 10 supported vegetables
// Everything else falls back to the backend color analysis or the manual grid.
(function () {
    const video = document.getElementById('camera');
    const overlay = document.getElementById('overlay');
    const scanline = document.getElementById('scanline');
    const statusEl = document.getElementById('camera-status');
    const alertEl = document.getElementById('camera-alert');
    const startBtn = document.getElementById('btn-start');
    const captureBtn = document.getElementById('btn-capture');
    const deepScanBtn = document.getElementById('btn-deep-scan');
    const stopBtn = document.getElementById('btn-stop');
    const modelStatus = document.getElementById('model-status');
    const aiResult = document.getElementById('ai-result');
    const detectedList = document.getElementById('detected-list');
    const detCount = document.getElementById('det-count');
    const vegGrid = document.getElementById('veg-grid');

    let stream = null;
    let cocoLoop = null;
    let mobileNetLoop = null;
    const cocoStability = {};   // COCO class -> consecutive frames seen
    const mnStability = {};     // vegetable name -> consecutive frames seen

    // ---------- Detected ingredients list ----------
    function renderDetected() {
        const list = sraGetIngredients();
        sraUpdateBadge();
        detCount.textContent = list.length;
        detectedList.innerHTML = '';
        if (list.length === 0) {
            detectedList.innerHTML = '<span class="text-muted small">Nothing detected yet. Use the camera or the manual grid.</span>';
        }
        list.forEach(function (item) {
            const chip = document.createElement('span');
            chip.className = 'ing-chip';
            chip.innerHTML = '<span class="emoji"></span><span class="name"></span>' +
                '<button title="Remove" aria-label="Remove ' + item.name + '">&times;</button>';
            chip.querySelector('.emoji').textContent = sraEmoji(item.name);
            chip.querySelector('.name').textContent = item.name;
            chip.querySelector('button').addEventListener('click', function () {
                sraRemoveIngredient(item.name);
                renderDetected();
                renderGridSelection();
            });
            detectedList.appendChild(chip);
        });
    }

    function addSuggested(name, note) {
        if (sraAddIngredient(name)) {
            sraToast(sraPretty(name) + ' added - please verify' + (note ? ' (' + note + ')' : ''), 'success');
            renderDetected();
            renderGridSelection();
            return true;
        }
        return false;
    }

    // ---------- Manual selection grid ----------
    function renderGridSelection() {
        const names = sraAvailableNames();
        vegGrid.querySelectorAll('.veg-tile').forEach(function (tile) {
            tile.classList.toggle('selected', names.includes(tile.dataset.name.toLowerCase()));
        });
    }

    async function loadVegGrid() {
        try {
            const vegetables = await sraApi('/api/ingredients?category=VEGETABLE');
            vegGrid.innerHTML = '';
            vegetables.forEach(function (veg) {
                const col = document.createElement('div');
                col.className = 'col';
                const tile = document.createElement('div');
                tile.className = 'veg-tile';
                tile.dataset.name = veg.name;
                tile.innerHTML = '<div class="ing-emoji"></div><div class="small fw-semibold mt-1"></div>';
                tile.querySelector('.ing-emoji').textContent = sraEmoji(veg.name);
                tile.querySelector('.small').textContent = veg.name;
                tile.addEventListener('click', function () {
                    if (sraAddIngredient(veg.name)) {
                        sraToast(sraPretty(veg.name) + ' added', 'success');
                    } else {
                        sraRemoveIngredient(veg.name);
                        sraToast(sraPretty(veg.name) + ' removed', 'info');
                    }
                    renderDetected();
                    renderGridSelection();
                });
                col.appendChild(tile);
                vegGrid.appendChild(col);
            });
            renderGridSelection();
        } catch (e) {
            vegGrid.innerHTML = '<div class="col-12 text-danger small">' + e.message + '</div>';
        }
    }

    // ---------- Camera ----------
    function setCameraStatus(text) {
        statusEl.textContent = text;
    }

    async function startCamera() {
        try {
            stream = await sraStartCamera(video);
            alertEl.classList.add('d-none');
            startBtn.classList.add('d-none');
            stopBtn.classList.remove('d-none');
            captureBtn.disabled = false;
            deepScanBtn.disabled = false;
            scanline.classList.add('active');
            setCameraStatus('Camera active - hold a vegetable in view');
            initLiveDetection();
        } catch (err) {
            alertEl.textContent = sraCameraErrorText(err);
            alertEl.classList.remove('d-none');
            setCameraStatus('Camera unavailable');
        }
    }

    function stopCamera() {
        if (cocoLoop) { clearInterval(cocoLoop); cocoLoop = null; }
        if (mobileNetLoop) { clearInterval(mobileNetLoop); mobileNetLoop = null; }
        sraStopCamera(stream);
        stream = null;
        video.srcObject = null;
        const ctx = overlay.getContext('2d');
        ctx.clearRect(0, 0, overlay.width, overlay.height);
        scanline.classList.remove('active');
        stopBtn.classList.add('d-none');
        startBtn.classList.remove('d-none');
        captureBtn.disabled = true;
        deepScanBtn.disabled = true;
        setCameraStatus('Camera is off');
    }

    // ---------- Live detection: COCO-SSD boxes ----------
    function trackStability(store, key, seen, hit) {
        if (seen) {
            store[key] = (store[key] || 0) + 1;
            if (store[key] >= hit) {
                store[key] = 0;
                return true;
            }
        } else {
            store[key] = 0;
        }
        return false;
    }

    async function initLiveDetection() {
        const [coco, mobileNet] = await Promise.all([sraLoadModel(), sraLoadMobileNet()]);
        if (!coco && !mobileNet) {
            modelStatus.innerHTML = '<span class="text-warning">Live detection models could not be loaded ' +
                '(offline?). Capture analysis and manual selection still work.</span>';
            return;
        }
        modelStatus.innerHTML = '<span class="text-success">Live recognition active:</span> ' +
            '<strong>Carrot, Cauliflower, Cabbage, Cucumber, Capsicum</strong> (+ Tomato/Lemon hints). ' +
            'For Tomato, Onion, Potato, Brinjal and Beans use <strong>Deep AI Scan</strong> or the manual grid.';

        if (coco) {
            cocoLoop = setInterval(async function () {
                if (!stream || video.readyState < 2) return;
                let predictions = [];
                try {
                    predictions = await coco.detect(video, 6, 0.45);
                } catch (e) {
                    return;
                }
                drawBoxes(predictions);
                const seen = {};
                predictions.forEach(function (p) {
                    seen[p.class] = true;
                    const mapped = SRA_COCO_MAP[p.class];
                    if (!mapped) return;
                    if (p.score >= 0.6 && trackStability(cocoStability, p.class, true, 3)) {
                        addSuggested(mapped, p.class + ' ' + Math.round(p.score * 100) + '%');
                    }
                });
                Object.keys(cocoStability).forEach(function (cls) {
                    if (!seen[cls]) cocoStability[cls] = 0;
                });
            }, 700);
        }

        if (mobileNet) {
            mobileNetLoop = setInterval(async function () {
                if (!stream || video.readyState < 2) return;
                const suggestions = await sraMobileNetSuggest(video);
                const seen = {};
                suggestions.forEach(function (s) {
                    seen[s.name] = true;
                    const need = s.strong ? 2 : 3;
                    const minConf = s.strong ? 0.4 : 0.5;
                    if (s.confidence >= minConf && trackStability(mnStability, s.name, true, need)) {
                        addSuggested(s.name, s.original + ' ' + Math.round(s.confidence * 100) + '%');
                    }
                });
                Object.keys(mnStability).forEach(function (name) {
                    if (!seen[name]) mnStability[name] = 0;
                });
            }, 900);
        }
    }

    function drawBoxes(predictions) {
        if (!stream) return;
        overlay.width = video.videoWidth;
        overlay.height = video.videoHeight;
        const ctx = overlay.getContext('2d');
        ctx.clearRect(0, 0, overlay.width, overlay.height);
        predictions.forEach(function (p) {
            const supported = !!SRA_COCO_MAP[p.class];
            ctx.strokeStyle = supported ? '#4caf50' : 'rgba(255,255,255,.5)';
            ctx.fillStyle = supported ? '#4caf50' : 'rgba(255,255,255,.7)';
            ctx.lineWidth = 3;
            const [x, y, w, h] = p.bbox;
            ctx.strokeRect(x, y, w, h);
            const label = supported
                ? (p.class + ' (' + Math.round(p.score * 100) + '%)')
                : p.class;
            ctx.font = '16px sans-serif';
            ctx.fillText(label, x + 4, Math.max(18, y - 6));
        });
    }

    // ---------- AI result bars ----------
    function renderAiResults(title, suggestions) {
        aiResult.classList.remove('d-none');
        aiResult.innerHTML = '<div class="small fw-semibold mb-1">' + title + '</div>';
        suggestions.forEach(function (s) {
            const pct = Math.round(s.confidence * 100);
            const row = document.createElement('div');
            row.className = 'ai-bar-row';
            row.innerHTML =
                '<div class="d-flex justify-content-between small"><span class="ai-bar-name"></span>' +
                '<span>' + pct + '%</span></div>' +
                '<div class="ai-bar-track"><div class="ai-bar-fill" style="width:' + pct + '%"></div></div>';
            row.querySelector('.ai-bar-name').innerHTML = sraEmoji(s.name) + ' ' + s.name +
                (s.original ? ' <span class="text-muted">(' + s.original + ')</span>' : '');
            aiResult.appendChild(row);
        });
    }

    function captureCanvas() {
        const canvas = document.createElement('canvas');
        canvas.width = video.videoWidth;
        canvas.height = video.videoHeight;
        canvas.getContext('2d').drawImage(video, 0, 0);
        return canvas;
    }

    // ---------- Capture & Analyze (MobileNet -> backend color fallback) ----------
    async function captureAndAnalyze() {
        if (!stream || video.videoWidth === 0) {
            sraToast('Start the camera first.', 'warning');
            return;
        }
        captureBtn.disabled = true;
        setCameraStatus('Analyzing captured image...');
        const addedNames = [];
        try {
            const canvas = captureCanvas();

            const suggestions = await sraMobileNetSuggest(canvas);
            suggestions.forEach(function (s) {
                if (s.strong && s.confidence >= 0.35 && sraAddIngredient(s.name)) {
                    addedNames.push(s.name);
                }
            });

            if (addedNames.length === 0) {
                const form = new FormData();
                const blob = await new Promise(function (resolve) {
                    canvas.toBlob(resolve, 'image/png');
                });
                form.append('image', blob, 'capture.png');
                const result = await sraApi('/api/ingredients/recognize', { method: 'POST', body: form });
                (result.recognized || []).forEach(function (item) {
                    if (item.confidence >= 0.2 && sraAddIngredient(item.name)) {
                        addedNames.push(item.name);
                    }
                });
                if (result.recognized && result.recognized.length) {
                    renderAiResults('Color analysis (server fallback):',
                        result.recognized.map(function (i) {
                            return { name: sraPretty(i.name), confidence: i.confidence };
                        }));
                }
            } else {
                renderAiResults('Image analysis (on-device MobileNet):', suggestions);
            }

            if (addedNames.length > 0) {
                sraToast('Added: ' + addedNames.join(', ') + ' - verify in the list.', 'success');
            } else {
                sraToast('No confident match. Try Deep AI Scan or the manual grid.', 'warning');
            }
            renderDetected();
            renderGridSelection();
        } catch (e) {
            sraToast(e.message, 'error');
        } finally {
            captureBtn.disabled = false;
            setCameraStatus('Camera active - hold a vegetable in view');
        }
    }

    // ---------- Deep AI Scan (CLIP zero-shot, all 10 vegetables) ----------
    async function deepScan() {
        if (!stream || video.videoWidth === 0) {
            sraToast('Start the camera first.', 'warning');
            return;
        }
        deepScanBtn.disabled = true;
        const originalLabel = modelStatus.innerHTML;
        modelStatus.innerHTML = 'Deep AI Scan: loading CLIP model (~90 MB, one-time download, then cached)...';
        try {
            const canvas = captureCanvas();
            const suggestions = await sraClipSuggest(canvas);
            modelStatus.innerHTML = originalLabel;

            if (suggestions.length && suggestions[0].confidence >= 0.3) {
                const top = suggestions[0];
                addSuggested(top.name, 'CLIP ' + Math.round(top.confidence * 100) + '%');
                renderAiResults('Deep AI Scan results (CLIP zero-shot):', suggestions.slice(0, 4));
            } else {
                renderAiResults('Deep AI Scan results (CLIP zero-shot):', suggestions.slice(0, 4));
                sraToast('Deep AI Scan is not confident. Fill the frame with a single vegetable and retry, or use the manual grid.', 'warning');
            }
            renderDetected();
            renderGridSelection();
        } catch (e) {
            modelStatus.innerHTML = originalLabel;
            sraToast('Deep AI Scan failed: ' + e.message + ' (needs internet for the first download)', 'error');
        } finally {
            deepScanBtn.disabled = false;
        }
    }

    startBtn.addEventListener('click', startCamera);
    stopBtn.addEventListener('click', stopCamera);
    captureBtn.addEventListener('click', captureAndAnalyze);
    deepScanBtn.addEventListener('click', deepScan);
    window.addEventListener('pagehide', stopCamera);

    renderDetected();
    loadVegGrid();
    preloadModels();

    // Warm up the recognition models on page load so camera start is instant.
    async function preloadModels() {
        modelStatus.textContent = 'Live detection models: loading (COCO-SSD + MobileNet)...';
        const [coco, mobileNet] = await Promise.all([sraLoadModel(), sraLoadMobileNet()]);
        if (!coco && !mobileNet) {
            modelStatus.innerHTML = '<span class="text-warning">Live detection models could not be loaded ' +
                '(offline?). Capture analysis and manual selection still work.</span>';
        } else {
            modelStatus.innerHTML = '<span class="text-success">Live models ready.</span> ' +
                'Start the camera to begin recognition.';
        }
    }
})();
