document.addEventListener("DOMContentLoaded", () => {
    const qtyInput = document.getElementById("ticketQuantity");
    const totalPreview = document.getElementById("estimatedTotal");

    if (qtyInput && totalPreview) {
        const unitPrice = parseFloat(totalPreview.dataset.unitPrice || "0");
        const updateTotal = () => {
            const qty = Math.max(1, parseInt(qtyInput.value || "1", 10) || 1);
            if (unitPrice <= 0) {
                totalPreview.textContent = "Free (0.00 EGP)";
            } else {
                totalPreview.textContent = (unitPrice * qty).toFixed(2) + " EGP";
            }
        };
        qtyInput.addEventListener("input", updateTotal);
        qtyInput.addEventListener("change", updateTotal);
        updateTotal();
    }

    const checkoutQty = document.getElementById("ticketQuantity");
    const summaryTotal = document.getElementById("summaryTotal");

    if (checkoutQty && summaryTotal && checkoutQty.tagName === "SELECT") {
        const unitPrice = parseFloat(checkoutQty.dataset.unitPrice || "0");
        const refreshSummary = () => {
            const qty = Math.max(1, parseInt(checkoutQty.value || "1", 10) || 1);
            summaryTotal.textContent = unitPrice <= 0 ? "Free" : (unitPrice * qty).toFixed(2) + " EGP";
        };
        checkoutQty.addEventListener("change", refreshSummary);
        refreshSummary();
    }

    const cardNumber = document.getElementById("cardNumber");
    const cardNumberPreview = document.getElementById("cardNumberPreview");
    const cardBrandLabel = document.getElementById("cardBrandLabel");

    const brandOf = (digits) => {
        if (digits.startsWith("4")) return "Visa";
        if (digits.startsWith("34") || digits.startsWith("37")) return "American Express";
        if (digits.startsWith("5") || digits.startsWith("2")) return "Mastercard";
        if (digits.startsWith("6")) return "Discover";
        return "Card";
    };

    if (cardNumber) {
        const renderCard = () => {
            const digits = cardNumber.value.replace(/\D/g, "").slice(0, 19);
            cardNumber.value = digits.replace(/(.{4})/g, "$1 ").trim();

            if (cardNumberPreview) {
                const padded = digits.padEnd(16, "•");
                cardNumberPreview.textContent = padded
                    .replace(/(.{4})/g, "$1 ")
                    .trim();
            }
            if (cardBrandLabel) {
                cardBrandLabel.textContent = digits.length >= 2 ? brandOf(digits) : "CampusHub Pay";
            }
        };
        cardNumber.addEventListener("input", renderCard);
        renderCard();
    }

    const expiry = document.getElementById("expiry");
    const expiryPreview = document.getElementById("cardExpiryPreview");

    if (expiry) {
        const renderExpiry = () => {
            const digits = expiry.value.replace(/\D/g, "").slice(0, 4);
            expiry.value = digits.length > 2 ? digits.slice(0, 2) + "/" + digits.slice(2) : digits;
            if (expiryPreview) {
                expiryPreview.textContent = expiry.value.length === 5 ? expiry.value : "MM/YY";
            }
        };
        expiry.addEventListener("input", renderExpiry);
        renderExpiry();
    }

    const nameInput = document.getElementById("cardholderName");
    const namePreview = document.getElementById("cardNamePreview");

    if (nameInput && namePreview) {
        const renderName = () => {
            const value = nameInput.value.trim();
            namePreview.textContent = value.length > 0 ? value.toUpperCase() : "YOUR NAME";
        };
        nameInput.addEventListener("input", renderName);
        renderName();
    }

    document.querySelectorAll("[data-confirm]").forEach((form) => {
        form.addEventListener("submit", (event) => {
            const message = form.getAttribute("data-confirm");
            if (message && !window.confirm(message)) {
                event.preventDefault();
            }
        });
    });
});

(() => {
    document.documentElement.classList.add("js");
    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const fine = window.matchMedia("(pointer: fine)").matches;
    const ready = (fn) => (document.readyState === "loading" ? document.addEventListener("DOMContentLoaded", fn) : fn());

    const ICONS = {
        "Technology": `<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="5" width="14" height="14" rx="2"/><rect x="9" y="9" width="6" height="6"/><path d="M9 2v3M15 2v3M9 19v3M15 19v3M2 9h3M2 15h3M19 9h3M19 15h3"/></svg>`,
        "Sports": `<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M8 4h8v5a4 4 0 0 1-8 0z"/><path d="M8 6H5a2 2 0 0 0 0 4h3M16 6h3a2 2 0 0 1 0 4h-3M12 13v4M8 21h8M10 17h4"/></svg>`,
        "Workshops": `<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M14.7 6.3a4 4 0 0 0-5.4 5.4L3 18l3 3 6.3-6.3a4 4 0 0 0 5.4-5.4l-2.5 2.5-2.4-.6-.6-2.4z"/></svg>`,
        "Entertainment": `<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18V6l10-2v12"/><circle cx="6.5" cy="18" r="2.5"/><circle cx="16.5" cy="16" r="2.5"/></svg>`,
        "Academic": `<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M2 9l10-5 10 5-10 5z"/><path d="M6 11.5V16c0 1.5 3 3 6 3s6-1.5 6-3v-4.5M22 9v6"/></svg>`,
        "Cultural": `<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10l9-6 9 6M5 10v8M9.5 10v8M14.5 10v8M19 10v8M3 20h18"/></svg>`,
        "_": `<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l2.6 5.6 6 .8-4.4 4.2 1.1 6-5.3-2.9-5.3 2.9 1.1-6L3.4 9.4l6-.8z"/></svg>` };
    const HUES = { Technology: [352, 8], Sports: [358, 18], Workshops: [346, 4], Entertainment: [340, 355], Academic: [350, 14], Cultural: [2, 24] };

    ready(() => {
        document.querySelectorAll(".event-card[data-category]").forEach((card, i) => {
            const cat = card.dataset.category;
            const seed = parseInt(card.dataset.seed || "0", 10) || i;
            const base = HUES[cat] || [(seed * 47) % 360, (seed * 47 + 60) % 360];
            card.style.setProperty("--h1", (base[0] + (seed % 5) * 3) % 360);
            card.style.setProperty("--h2", (base[1] + (seed % 7) * 2) % 360);
            const icon = card.querySelector(".art-icon");
            if (icon) icon.innerHTML = ICONS[cat] || ICONS._;
            card.classList.add("reveal");
            card.style.setProperty("--d", (i % 6) * 70 + "ms");

            if (reduce || !fine) return;
            card.addEventListener("pointermove", (e) => {
                const r = card.getBoundingClientRect();
                const px = (e.clientX - r.left) / r.width;
                const py = (e.clientY - r.top) / r.height;
                card.style.setProperty("--ty", ((px - 0.5) * 16).toFixed(2) + "deg");
                card.style.setProperty("--tx", ((0.5 - py) * 14).toFixed(2) + "deg");
                card.style.setProperty("--gx", (px * 100).toFixed(1) + "%");
                card.style.setProperty("--gy", (py * 100).toFixed(1) + "%");
                card.style.transition = "transform .08s linear, box-shadow .3s, border-color .3s";
            });
            card.addEventListener("pointerleave", () => {
                card.style.setProperty("--tx", "0deg");
                card.style.setProperty("--ty", "0deg");
                card.style.transition = "";
            });
        });

        const pc = document.querySelector(".payment-card-visual");
        if (pc && !reduce && fine) {
            pc.addEventListener("pointermove", (e) => {
                const r = pc.getBoundingClientRect();
                pc.style.setProperty("--ty", (((e.clientX - r.left) / r.width - 0.5) * 22).toFixed(1) + "deg");
                pc.style.setProperty("--tx", ((0.5 - (e.clientY - r.top) / r.height) * 18).toFixed(1) + "deg");
            });
            pc.addEventListener("pointerleave", () => { pc.style.setProperty("--tx", "0deg"); pc.style.setProperty("--ty", "0deg"); });
        }

        const targets = document.querySelectorAll(".page-header, .section-header, .filter-card, .detail-card, .panel, .kpi-card, .tile, .dash-hero, .dash-section-head, .table-wrap, .summary-panel, .pay-panel, .confirmation-card, .data-table, .activity-item, .toolbar, .form-layout");
        targets.forEach((el, i) => { el.classList.add("reveal"); if (!el.style.getPropertyValue("--d")) el.style.setProperty("--d", (i % 5) * 60 + "ms"); });
        const all = document.querySelectorAll(".reveal");
        if ("IntersectionObserver" in window && !reduce) {
            const io = new IntersectionObserver((entries) => entries.forEach((en) => {
                if (en.isIntersecting) { en.target.classList.add("in"); io.unobserve(en.target); }
            }), { threshold: 0, rootMargin: "0px 0px 200px 0px" });
            all.forEach((el) => io.observe(el));
            setTimeout(() => all.forEach((el) => el.classList.add("in")), 4000);
        } else {
            all.forEach((el) => el.classList.add("in"));
        }

        if (!reduce && fine) document.querySelectorAll(".kpi-card, .admin-hero").forEach((c) => {
            c.addEventListener("pointermove", (e) => { const r = c.getBoundingClientRect(); c.style.setProperty("--ry", (((e.clientX - r.left) / r.width - 0.5) * 8).toFixed(1) + "deg"); c.style.setProperty("--rx", ((0.5 - (e.clientY - r.top) / r.height) * 8).toFixed(1) + "deg"); });
            c.addEventListener("pointerleave", () => { c.style.setProperty("--rx", "0deg"); c.style.setProperty("--ry", "0deg"); });
        });

        document.querySelectorAll("[data-count]").forEach((el) => {
            const end = parseInt(el.textContent.replace(/\D/g, ""), 10);
            if (!isFinite(end) || reduce) return;
            const t0 = performance.now(), dur = 1400;
            const step = (t) => {
                const p = Math.min(1, (t - t0) / dur);
                el.textContent = Math.round(end * (1 - Math.pow(1 - p, 3))).toLocaleString("en-US");
                if (p < 1) requestAnimationFrame(step);
            };
            el.textContent = "0";
            requestAnimationFrame(step);
        });

        const stage = document.querySelector(".scene-stage");
        if (stage && !reduce && fine) {
            window.addEventListener("pointermove", (e) => {
                const x = e.clientX / window.innerWidth - 0.5, y = e.clientY / window.innerHeight - 0.5;
                stage.style.setProperty("--ry", (x * 40).toFixed(1) + "deg");
                stage.style.setProperty("--rx", (-14 + y * -24).toFixed(1) + "deg");
            }, { passive: true });
        }

        if (reduce) return;

        if (fine) {
            const g = document.createElement("div");
            g.id = "fx-glow";
            document.body.appendChild(g);
            window.addEventListener("pointermove", (e) => { g.style.transform = `translate(${e.clientX}px, ${e.clientY}px) translate(-50%, -50%)`; }, { passive: true });
        }

        const cv = document.createElement("canvas");
        cv.id = "fx-petals";
        document.body.prepend(cv);
        const ctx = cv.getContext("2d");
        let W, H, parts = [], running = true;
        const N = Math.min(60, Math.round(window.innerWidth / 24));
        const resize = () => { W = cv.width = window.innerWidth; H = cv.height = window.innerHeight; };
        resize();
        window.addEventListener("resize", resize);
        const spawn = (fresh) => ({
            x: Math.random() * W, y: fresh ? Math.random() * H : H + 10,
            r: Math.random() * 3 + 1, vy: -(Math.random() * 0.6 + 0.2), vx: (Math.random() - 0.5) * 0.3,
            h: 350 + Math.random() * 20, a: Math.random() * 0.25 + 0.12, ph: Math.random() * 6.28,
        });
        for (let i = 0; i < N; i++) parts.push(spawn(true));
        const draw = (t) => {
            if (!running) return;
            ctx.clearRect(0, 0, W, H);
            for (const p of parts) {
                p.y += p.vy; p.x += p.vx + Math.sin(t / 1200 + p.ph) * 0.25;
                if (p.y < -10) Object.assign(p, spawn(false));
                ctx.beginPath();
                ctx.fillStyle = `hsla(${p.h}, 80%, 48%, ${p.a})`;
                ctx.shadowBlur = 0;
                ctx.arc(p.x, p.y, p.r, 0, 6.283); ctx.fill();
            }
            requestAnimationFrame(draw);
        };
        requestAnimationFrame(draw);
        document.addEventListener("visibilitychange", () => {
            running = !document.hidden;
            if (running) requestAnimationFrame(draw);
        });
    });
})();

document.addEventListener("click", function (e) {
    var b = e.target.closest ? e.target.closest("[data-theme-toggle]") : null;
    if (!b) { return; }
    var next = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
    document.documentElement.setAttribute("data-theme", next);
    try { localStorage.setItem("campushub-theme", next); } catch (err) { }
});
