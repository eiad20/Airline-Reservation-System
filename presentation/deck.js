// slide navigation, speaker notes toggle, presentation timer, and keyboard shortcuts
let currentSlide = 0;
let showNotes = false;
let timerInterval = null;
let timerSeconds = 0;

const slides = document.querySelectorAll('.slide');
const slideCounter = document.getElementById('slide-counter');
const progressBar = document.getElementById('progress-bar');
const toggleNotesBtn = document.getElementById('toggle-notes-btn');
const slideDotsContainer = document.getElementById('slide-dots');
const timerPill = document.getElementById('timer-pill');

function buildDots() {
    if (!slideDotsContainer) return;
    slideDotsContainer.innerHTML = '';
    slides.forEach((slide, idx) => {
        const dot = document.createElement('button');
        dot.className = 'slide-dot';
        dot.title = `Slide ${idx + 1}: ${slide.dataset.title || ''}`;
        dot.setAttribute('aria-label', `Go to slide ${idx + 1}`);
        dot.addEventListener('click', () => goToSlide(idx));
        slideDotsContainer.appendChild(dot);
    });
}

function updateSlide() {
    slides.forEach((slide, index) => {
        slide.classList.toggle('active', index === currentSlide);
    });
    const dots = document.querySelectorAll('.slide-dot');
    dots.forEach((dot, index) => {
        dot.classList.toggle('active', index === currentSlide);
    });

    slideCounter.textContent = `Slide ${currentSlide + 1} of ${slides.length}`;
    progressBar.style.width = `${((currentSlide + 1) / slides.length) * 100}%`;

    document.getElementById('prev-btn').disabled = (currentSlide === 0);
    document.getElementById('next-btn').disabled = (currentSlide === slides.length - 1);

    // scroll slide stage back to top on slide switch
    const main = document.getElementById('presentation-container');
    if (main) main.scrollTop = 0;
}

function goToSlide(idx) {
    if (idx >= 0 && idx < slides.length) {
        currentSlide = idx;
        updateSlide();
    }
}

function nextSlide() {
    if (currentSlide < slides.length - 1) {
        currentSlide++;
        updateSlide();
    }
}

function prevSlide() {
    if (currentSlide > 0) {
        currentSlide--;
        updateSlide();
    }
}

function toggleSpeakerNotes() {
    showNotes = !showNotes;
    document.querySelectorAll('.speaker-note').forEach(note => {
        note.classList.toggle('visible', showNotes);
    });
    toggleNotesBtn.textContent = showNotes ? '🎙️ Speaker Notes: ON' : '🎙️ Speaker Notes: OFF';
}

// clickable 15-minute presentation stopwatch (click to start/pause, double-click to reset)
function formatTime(sec) {
    const m = String(Math.floor(sec / 60)).padStart(2, '0');
    const s = String(sec % 60).padStart(2, '0');
    return `${m}:${s}`;
}

function updateTimerDisplay() {
    if (!timerPill) return;
    timerPill.textContent = `⏱ ${formatTime(timerSeconds)} / 15:00`;
    timerPill.classList.toggle('warn', timerSeconds >= 660 && timerSeconds < 780);
    timerPill.classList.toggle('over', timerSeconds >= 780);
}

function toggleTimer() {
    if (timerInterval) {
        clearInterval(timerInterval);
        timerInterval = null;
        return;
    }
    timerInterval = setInterval(() => {
        timerSeconds++;
        updateTimerDisplay();
    }, 1000);
}

function resetTimer() {
    if (timerInterval) {
        clearInterval(timerInterval);
        timerInterval = null;
    }
    timerSeconds = 0;
    updateTimerDisplay();
}

document.addEventListener('keydown', (e) => {
    // if uml modal is open let uml-viewer handle keys
    const umlModal = document.getElementById('uml-modal');
    const umlOpen = umlModal && umlModal.classList.contains('open');

    if (e.key === 'Escape' && umlOpen) {
        closeUmlModal();
        return;
    }
    if (umlOpen) {
        if (e.key === '+' || e.key === '=') { e.preventDefault(); zoomUml(1.22); }
        else if (e.key === '-') { e.preventDefault(); zoomUml(1 / 1.22); }
        else if (e.key === '0') { e.preventDefault(); fitUml(); }
        return;
    }

    if (e.key === 'ArrowRight' || e.key === ' ') {
        if (document.activeElement && document.activeElement.tagName === 'BUTTON') return;
        e.preventDefault();
        nextSlide();
    } else if (e.key === 'ArrowLeft') {
        e.preventDefault();
        prevSlide();
    } else if (e.key === 'n' || e.key === 'N') {
        toggleSpeakerNotes();
    } else if (e.key === 'u' || e.key === 'U') {
        openUmlModal('all');
    }
});

buildDots();
updateSlide();
updateTimerDisplay();

// optional url query params like ?slide=3 or ?uml=payment for direct bookmarking
const params = new URLSearchParams(window.location.search);
const initialSlide = parseInt(params.get('slide'), 10);
if (!Number.isNaN(initialSlide) && initialSlide >= 1 && initialSlide <= slides.length) {
    slides[initialSlide - 1].style.animation = 'none';
    goToSlide(initialSlide - 1);
}
const initialUml = params.get('uml');
if (initialUml && typeof window.openUmlModal === 'function') {
    window.openUmlModal(initialUml);
}
