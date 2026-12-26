(() => {
    const carousel = document.querySelector("[data-product-carousel]");
    if (!carousel) return;

    const slides = Array.from(carousel.querySelectorAll(".showcase-slide"));
    const dots = Array.from(carousel.querySelectorAll("[data-carousel-dot]"));
    const currentLabel = carousel.querySelector("[data-carousel-current]");
    const previousButton = carousel.querySelector("[data-carousel-prev]");
    const nextButton = carousel.querySelector("[data-carousel-next]");
    if (slides.length < 2 || dots.length !== slides.length) return;

    const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const intervalMs = 6000;
    let activeIndex = 0;
    let timerId;

    const pause = () => {
        window.clearInterval(timerId);
        timerId = undefined;
    };

    const showSlide = (index) => {
        activeIndex = (index + slides.length) % slides.length;
        slides.forEach((slide, slideIndex) => {
            const isActive = slideIndex === activeIndex;
            slide.classList.toggle("is-active", isActive);
            slide.setAttribute("aria-hidden", String(!isActive));
            slide.inert = !isActive;
        });
        dots.forEach((dot, dotIndex) => {
            const isActive = dotIndex === activeIndex;
            dot.classList.toggle("is-active", isActive);
            dot.setAttribute("aria-pressed", String(isActive));
        });
        if (currentLabel) currentLabel.textContent = String(activeIndex + 1).padStart(2, "0");
    };

    const start = () => {
        pause();
        if (!prefersReducedMotion && !document.hidden
                && !carousel.matches(":hover")
                && !carousel.contains(document.activeElement)) {
            timerId = window.setInterval(() => showSlide(activeIndex + 1), intervalMs);
        }
    };

    previousButton?.addEventListener("click", () => {
        showSlide(activeIndex - 1);
        start();
    });
    nextButton?.addEventListener("click", () => {
        showSlide(activeIndex + 1);
        start();
    });
    dots.forEach((dot) => dot.addEventListener("click", () => {
        showSlide(Number(dot.dataset.carouselDot));
        start();
    }));

    carousel.addEventListener("pointerenter", pause);
    carousel.addEventListener("pointerleave", () => {
        if (!carousel.contains(document.activeElement)) start();
    });
    carousel.addEventListener("focusin", pause);
    carousel.addEventListener("focusout", (event) => {
        if (!event.relatedTarget || !carousel.contains(event.relatedTarget)) start();
    });
    document.addEventListener("visibilitychange", () => document.hidden ? pause() : start());

    showSlide(activeIndex);
    start();
})();
