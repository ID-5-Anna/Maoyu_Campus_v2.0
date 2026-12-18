(() => {
    const images = ["media/watercolor-sequence-1.webp", "media/watercolor-sequence-2.webp", "media/watercolor-sequence-3.webp", "media/watercolor-sequence-4.webp", "media/watercolor-sequence-5.webp", "media/watercolor-sequence-6.webp", "media/watercolor-sequence-7.webp", "media/watercolor-sequence-8.webp", "media/watercolor-sequence-9.webp"];
    const backdrop = document.createElement('div');
    backdrop.className = 'watercolor-backdrop'; backdrop.setAttribute('aria-hidden', 'true');
    const layers = [document.createElement('div'), document.createElement('div')];
    layers.forEach(layer => { layer.className = 'watercolor-slide'; backdrop.append(layer); });
    document.body.prepend(backdrop);
    // Keep the artwork's upper edge below the navigation, including mobile wrapping.
    const navigation = document.querySelector('.navbar');
    function alignBackground() {
        const bottom = navigation ? Math.max(0, navigation.getBoundingClientRect().bottom) : 0;
        backdrop.style.setProperty('--watercolor-top', `${bottom}px`);
    }
    alignBackground();
    if (navigation) new ResizeObserver(alignBackground).observe(navigation);
    window.addEventListener('resize', alignBackground, {passive: true});
    window.addEventListener('scroll', alignBackground, {passive: true});
    const reduced = matchMedia('(prefers-reduced-motion: reduce)');
    let current = 0, active = 0, timer = null, busy = false;
    layers[0].style.backgroundImage = `url("${images[0]}")`;
    requestAnimationFrame(() => layers[0].classList.add('is-visible'));
    async function advance() {
        if (busy || document.hidden || reduced.matches) return;
        busy = true;
        const next = (current + 1) % images.length;
        const preload = new Image(); preload.src = images[next];
        try {
            await preload.decode();
            if (document.hidden || reduced.matches) return;
            const incoming = 1 - active;
            layers[incoming].style.backgroundImage = `url("${images[next]}")`;
            layers[incoming].classList.add('is-visible'); layers[active].classList.remove('is-visible');
            active = incoming; current = next;
        } catch (_) { /* Keep the current illustration if a file cannot load. */ }
        finally { busy = false; }
    }
    function schedule() {
        clearInterval(timer);
        if (!document.hidden && !reduced.matches) timer = setInterval(advance, 14000);
    }
    reduced.addEventListener('change', schedule); document.addEventListener('visibilitychange', schedule); schedule();
})();
