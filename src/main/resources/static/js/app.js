/* ============================================================
   Smart Recipe AR - shared helpers used by every page
   ============================================================ */

// ---------- Toasts ----------
function sraToast(message, type) {
    type = type || 'info';
    let container = document.getElementById('sra-toast-container');
    if (!container) {
        container = document.createElement('div');
        container.id = 'sra-toast-container';
        container.className = 'toast-container position-fixed top-0 end-0 p-3';
        container.style.zIndex = '1080';
        document.body.appendChild(container);
    }
    const bgClass = type === 'error' ? 'text-bg-danger'
        : type === 'success' ? 'text-bg-success'
            : type === 'warning' ? 'text-bg-warning' : 'text-bg-primary';
    const el = document.createElement('div');
    el.className = 'toast align-items-center border-0 ' + bgClass;
    el.setAttribute('role', 'alert');
    el.innerHTML = '<div class="d-flex"><div class="toast-body"></div>' +
        '<button type="button" class="btn-close me-2 m-auto" data-bs-dismiss="toast"></button></div>';
    el.querySelector('.toast-body').textContent = message;
    container.appendChild(el);
    const t = new bootstrap.Toast(el, { delay: 3800 });
    t.show();
    el.addEventListener('hidden.bs.toast', function () { el.remove(); });
}

// ---------- API ----------
async function sraApi(path, options) {
    options = options || {};
    const opts = Object.assign({}, options);
    opts.headers = Object.assign({ 'Accept': 'application/json' }, options.headers || {});
    if (opts.body && !(opts.body instanceof FormData) && typeof opts.body !== 'string') {
        opts.headers['Content-Type'] = 'application/json';
        opts.body = JSON.stringify(opts.body);
    }
    let res;
    try {
        res = await fetch(path, opts);
    } catch (e) {
        throw new Error('Cannot reach the server. Make sure the Spring Boot app is running (http://localhost:8080).');
    }
    if (!res.ok) {
        let message = res.statusText;
        try {
            const body = await res.json();
            if (body && body.message) message = body.message;
        } catch (e) { /* response had no JSON body */ }
        const err = new Error(message);
        err.status = res.status;
        throw err;
    }
    if (res.status === 204) return null;
    return res.json();
}

// ---------- Emoji / pretty names ----------
const SRA_EMOJI = {
    'tomato': '🍅', 'onion': '🧅', 'potato': '🥔', 'carrot': '🥕',
    'cabbage': '🥬', 'cauliflower': '🥦', 'capsicum': '🫑', 'brinjal': '🍆',
    'cucumber': '🥒', 'beans': '🫘', 'spinach': '🥬', 'peas': '🫛',
    'green chili': '🌶️', 'garlic': '🧄', 'ginger': '🫚',
    'coriander leaves': '🌿', 'salt': '🧂', 'turmeric powder': '🟡',
    'red chili powder': '🌶️', 'cumin seeds': '🟤', 'coriander powder': '🌿',
    'garam masala': '🥘', 'mustard seeds': '🟤', 'black pepper': '⚫',
    'curry leaves': '🍃', 'asafoetida': '🧂', 'cooking oil': '🫗',
    'butter': '🧈', 'ghee': '🧈', 'rice': '🍚', 'basmati rice': '🍚',
    'all-purpose flour': '🌾', 'cornflour': '🌾', 'curd': '🥛', 'milk': '🥛',
    'cream': '🍦', 'cheese': '🧀', 'lemon': '🍋', 'sugar': '🍬',
    'soy sauce': '🍶', 'vinegar': '🍶', 'grated coconut': '🥥',
    'cashew nuts': '🥜'
};

function sraEmoji(name) {
    return SRA_EMOJI[String(name || '').trim().toLowerCase()] || '🥗';
}

function sraPretty(name) {
    const s = String(name || '').trim();
    return s ? s.charAt(0).toUpperCase() + s.slice(1) : '';
}

// ---------- Stored ingredients (localStorage) ----------
const SRA_ING_KEY = 'sra_ingredients';

function sraGetIngredients() {
    try {
        return JSON.parse(localStorage.getItem(SRA_ING_KEY)) || [];
    } catch (e) {
        return [];
    }
}

function sraSaveIngredients(list) {
    localStorage.setItem(SRA_ING_KEY, JSON.stringify(list));
    sraUpdateBadge();
}

function sraAddIngredient(name, qty) {
    const list = sraGetIngredients();
    if (list.some(function (i) { return i.name.toLowerCase() === name.toLowerCase(); })) {
        return false;
    }
    list.push({ name: name, qty: qty || '1' });
    sraSaveIngredients(list);
    return true;
}

function sraRemoveIngredient(name) {
    sraSaveIngredients(sraGetIngredients().filter(function (i) {
        return i.name.toLowerCase() !== name.toLowerCase();
    }));
}

function sraSetQty(name, qty) {
    const list = sraGetIngredients();
    const item = list.find(function (i) { return i.name.toLowerCase() === name.toLowerCase(); });
    if (item) {
        item.qty = qty;
        sraSaveIngredients(list);
    }
}

function sraClearIngredients() {
    sraSaveIngredients([]);
}

function sraAvailableNames() {
    return sraGetIngredients().map(function (i) { return i.name.toLowerCase(); });
}

// ---------- Navbar ----------
function sraUpdateBadge() {
    const badge = document.getElementById('nav-badge');
    if (badge) badge.textContent = sraGetIngredients().length;
}

function sraMarkActiveNav() {
    const page = document.body.getAttribute('data-page');
    document.querySelectorAll('[data-nav]').forEach(function (a) {
        if (a.getAttribute('data-nav') === page) a.classList.add('active');
    });
}

document.addEventListener('DOMContentLoaded', function () {
    sraUpdateBadge();
    sraMarkActiveNav();
});

// ---------- Camera ----------
async function sraStartCamera(videoEl) {
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        throw new Error('Camera API is not available in this browser. Camera access works on http://localhost or HTTPS only.');
    }
    const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: 'environment', width: { ideal: 1280 }, height: { ideal: 720 } },
        audio: false
    });
    videoEl.setAttribute('playsinline', 'true');
    videoEl.srcObject = stream;
    await videoEl.play();
    return stream;
}

function sraStopCamera(stream) {
    if (stream) stream.getTracks().forEach(function (t) { t.stop(); });
}

function sraCameraErrorText(err) {
    if (err && err.name === 'NotAllowedError') {
        return 'Camera permission was denied. Allow camera access in your browser settings, or use manual ingredient selection.';
    }
    if (err && err.name === 'NotFoundError') {
        return 'No camera was found on this device. Use manual ingredient selection instead.';
    }
    if (err && err.name === 'NotReadableError') {
        return 'The camera seems to be in use by another app. Close it and try again.';
    }
    return (err && err.message) ? err.message : 'Could not start the camera.';
}

// ---------- TensorFlow.js vegetable recognition (optional enhancement) ----------
let sraCocoModel = null;
let sraCocoFailed = false;

// COCO-SSD is a general object detector. Its food classes that overlap our
// supported list are "carrot" and "broccoli"; broccoli is mapped to the
// visually similar Cauliflower and the user is asked to verify the result.
const SRA_COCO_MAP = { 'carrot': 'Carrot', 'broccoli': 'Cauliflower' };

async function sraLoadModel() {
    if (sraCocoModel) return sraCocoModel;
    if (sraCocoFailed || typeof cocoSsd === 'undefined') return null;
    try {
        if (typeof tf !== 'undefined') await tf.ready();
        sraCocoModel = await cocoSsd.load({ base: 'lite_mobilenet_v2' });
        return sraCocoModel;
    } catch (e) {
        sraCocoFailed = true;
        console.warn('Live detection model could not be loaded (are you offline?)', e);
        return null;
    }
}

// MobileNet ImageNet classifier. These ImageNet-1k classes genuinely overlap
// the supported vegetables; "orange" maps to Tomato only as a weak visual
// hint (round red fruit) and the user is always asked to verify.
const SRA_IMAGENET_MAP = {
    'cauliflower': { name: 'Cauliflower', strong: true },
    'broccoli': { name: 'Cauliflower', strong: false },
    'head cabbage': { name: 'Cabbage', strong: true },
    'cucumber, cuke': { name: 'Cucumber', strong: true },
    'bell pepper': { name: 'Capsicum', strong: true },
    'zucchini, courgette': { name: 'Cucumber', strong: false },
    'orange': { name: 'Tomato', strong: false },
    'lemon': { name: 'Lemon', strong: true }
};

let sraMobileNetModel = null;
let sraMobileNetFailed = false;

async function sraLoadMobileNet() {
    if (sraMobileNetModel) return sraMobileNetModel;
    if (sraMobileNetFailed || typeof mobilenet === 'undefined') return null;
    try {
        if (typeof tf !== 'undefined') await tf.ready();
        sraMobileNetModel = await mobilenet.load({ version: 2, alpha: 1.0 });
        return sraMobileNetModel;
    } catch (e) {
        sraMobileNetFailed = true;
        console.warn('MobileNet classifier could not be loaded (are you offline?)', e);
        return null;
    }
}

// Returns supported-ingredient suggestions [{name, confidence, strong, original}]
// for a video/img/canvas element. Empty when no model is available.
async function sraMobileNetSuggest(source) {
    const model = await sraLoadMobileNet();
    if (!model) return [];
    let results;
    try {
        results = await model.classify(source, 4);
    } catch (e) {
        return [];
    }
    const out = [];
    results.forEach(function (r) {
        const mapped = SRA_IMAGENET_MAP[r.className];
        if (mapped && !out.some(function (o) { return o.name === mapped.name; })) {
            out.push({ name: mapped.name, confidence: r.probability, strong: mapped.strong, original: r.className });
        }
    });
    return out;
}

// ---------- Optional deep scan: CLIP zero-shot classification ----------
// Recognizes ALL supported vegetables (incl. tomato, onion, potato, brinjal)
// from a single frame without any task-specific training. The model
// (~90 MB) is downloaded on demand from a public CDN and cached by the
// browser; nothing is trained or claimed to be trained by this project.
const SRA_CLIP_LABELS = ['tomato', 'onion', 'potato', 'carrot', 'cabbage',
    'cauliflower', 'capsicum', 'brinjal', 'cucumber', 'beans'];
const SRA_CLIP_URL = 'https://cdn.jsdelivr.net/npm/@huggingface/transformers@4.3.2';
const SRA_CLIP_MODEL = 'Xenova/clip-vit-base-patch32';

let sraClipModel = null;
let sraClipLoading = null;
let sraClipFailed = false;

function sraClipReady() {
    return !!sraClipModel;
}

async function sraLoadClip(onProgress) {
    if (sraClipModel) return sraClipModel;
    if (sraClipFailed) return null;
    if (!sraClipLoading) {
        sraClipLoading = (async function () {
            const mod = await import(SRA_CLIP_URL);
            mod.env.allowLocalModels = false;
            const clip = await mod.pipeline('zero-shot-image-classification', SRA_CLIP_MODEL,
                { progress_callback: onProgress || function () { } });
            sraClipModel = { pipeline: clip, lib: mod };
            return sraClipModel;
        })();
        sraClipLoading.catch(function (e) {
            sraClipFailed = true;
            sraClipLoading = null;
            console.warn('Deep AI model (CLIP) could not be loaded', e);
        });
    }
    return sraClipLoading;
}

async function sraClipSuggest(canvasOrVideo) {
    const loaded = await sraLoadClip();
    if (!loaded) return [];
    let w = canvasOrVideo.videoWidth || canvasOrVideo.width;
    let h = canvasOrVideo.videoHeight || canvasOrVideo.height;
    if (!w || !h) return [];
    const scale = Math.min(1, 512 / Math.max(w, h));
    const c = document.createElement('canvas');
    c.width = Math.round(w * scale);
    c.height = Math.round(h * scale);
    c.getContext('2d').drawImage(canvasOrVideo, 0, 0, c.width, c.height);
    let image;
    try {
        const blob = await new Promise(function (resolve) {
            c.toBlob(resolve, 'image/jpeg', 0.85);
        });
        image = await loaded.lib.RawImage.fromBlob(blob);
    } catch (e) {
        image = c.toDataURL('image/jpeg', 0.85);
    }
    const out = await loaded.pipeline(image, SRA_CLIP_LABELS);
    return out.map(function (r) {
        return { name: sraPretty(r.label), confidence: r.score };
    });
}

// ---------- Sounds ----------
function sraPlayFoundJingle() {
    try {
        const ctx = new (window.AudioContext || window.webkitAudioContext)();
        [523.25, 659.25, 783.99].forEach(function (freq, i) {
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();
            osc.connect(gain);
            gain.connect(ctx.destination);
            osc.type = 'triangle';
            osc.frequency.value = freq;
            const t0 = ctx.currentTime + i * 0.12;
            gain.gain.setValueAtTime(0.25, t0);
            gain.gain.exponentialRampToValueAtTime(0.001, t0 + 0.25);
            osc.start(t0);
            osc.stop(t0 + 0.25);
        });
    } catch (e) { /* audio not available */ }
}

// ---------- Misc ----------
function sraQueryParam(name) {
    return new URLSearchParams(window.location.search).get(name);
}

function sraFormatDuration(totalSeconds) {
    const m = Math.floor(totalSeconds / 60);
    const s = totalSeconds % 60;
    return String(m).padStart(2, '0') + ':' + String(s).padStart(2, '0');
}

function sraFormatTime(minutes) {
    if (minutes >= 60) {
        const h = Math.floor(minutes / 60);
        const m = minutes % 60;
        return h + ' hr' + (m ? ' ' + m + ' min' : '');
    }
    return minutes + ' min';
}

function sraTimerBeep() {
    try {
        const ctx = new (window.AudioContext || window.webkitAudioContext)();
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.type = 'sine';
        osc.frequency.value = 880;
        gain.gain.setValueAtTime(0.4, ctx.currentTime);
        gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.9);
        osc.start();
        osc.stop(ctx.currentTime + 0.9);
    } catch (e) { /* audio not available */ }
}
