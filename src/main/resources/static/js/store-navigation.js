(() => {
    const items = Array.from(document.querySelectorAll("[data-nav-item]"));
    if (!items.length) return;

    const closeItem = (item) => {
        item.classList.remove("is-open");
        item.querySelector(".nav-menu-toggle")?.setAttribute("aria-expanded", "false");
    };

    items.forEach((item) => {
        const toggle = item.querySelector(".nav-menu-toggle");
        item.addEventListener("pointerenter", (event) => {
            if (event.pointerType === "touch") return;
            item.classList.add("is-open");
            toggle?.setAttribute("aria-expanded", "true");
        });
        item.addEventListener("pointerleave", (event) => {
            if (event.pointerType === "touch") return;
            if (!item.contains(document.activeElement)) closeItem(item);
        });
        item.addEventListener("focusin", () => {
            item.classList.add("is-open");
            toggle?.setAttribute("aria-expanded", "true");
        });
        item.addEventListener("focusout", (event) => {
            if (!event.relatedTarget || !item.contains(event.relatedTarget)) closeItem(item);
        });
        toggle?.addEventListener("click", () => {
            const open = !item.classList.contains("is-open");
            items.forEach(closeItem);
            if (open) {
                item.classList.add("is-open");
                toggle.setAttribute("aria-expanded", "true");
            }
        });
    });

    document.addEventListener("click", (event) => {
        if (!event.target.closest("[data-nav-item]")) items.forEach(closeItem);
    });
    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape") items.forEach(closeItem);
    });
})();
