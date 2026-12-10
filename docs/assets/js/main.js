(function () {
  "use strict";

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));
  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  const fallbackRelease = {
    version: "1.8.1",
    date: "2026-12-09",
    file: "download/Swemory-1.8.1.apk",
    sizeBytes: 23367590,
    sizeHuman: "22,3 МБ",
    sha256: "F1564DF44A73D3077872D80C53EED9C6C7E7FE1291DED3B2B3F972DF2222E357",
    minAndroid: "8.0"
  };

  let release = { ...fallbackRelease };
  let toastTimer = 0;

  function formatBytes(bytes) {
    if (!Number.isFinite(bytes) || bytes <= 0) return "";
    const units = ["Б", "КБ", "МБ", "ГБ"];
    let value = bytes;
    let unit = 0;
    while (value >= 1024 && unit < units.length - 1) {
      value /= 1024;
      unit += 1;
    }
    const digits = unit === 0 ? 0 : 1;
    return value.toLocaleString("ru-RU", { maximumFractionDigits: digits }) + " " + units[unit];
  }

  function humanDate(value) {
    const date = new Date(value + "T00:00:00");
    if (Number.isNaN(date.getTime())) return value;
    return new Intl.DateTimeFormat("ru-RU", { day: "numeric", month: "long", year: "numeric" }).format(date);
  }

  function applyRelease(data) {
    release = { ...fallbackRelease, ...data };
    const fileName = release.file.split("/").pop();
    const shortHash = release.sha256.slice(0, 4) + "…" + release.sha256.slice(-4);
    const size = release.sizeHuman || formatBytes(release.sizeBytes);
    const sizeBytes = Number.isFinite(release.sizeBytes)
      ? release.sizeBytes.toLocaleString("ru-RU").replace(/,/g, " ")
      : "";

    $$("[data-version]").forEach((node) => { node.textContent = release.version; });
    $$("[data-size]").forEach((node) => { node.textContent = size; });
    $$("[data-size-bytes]").forEach((node) => { node.textContent = sizeBytes; });
    $$("[data-min-android]").forEach((node) => { node.textContent = release.minAndroid; });
    $$("[data-file]").forEach((node) => { node.textContent = fileName; });
    $$("[data-hash-short]").forEach((node) => { node.textContent = shortHash; });
    $$("[data-hash-full]").forEach((node) => { node.textContent = release.sha256; });
    $$("[data-release-date]").forEach((node) => {
      node.textContent = humanDate(release.date);
      node.setAttribute("datetime", release.date);
    });
    $$("[data-download]").forEach((link) => {
      link.setAttribute("href", release.file);
      link.setAttribute("download", fileName);
    });

    const schema = $('script[type="application/ld+json"]');
    if (schema) {
      try {
        const json = JSON.parse(schema.textContent);
        json.softwareVersion = release.version;
        json.downloadUrl = new URL(release.file, window.location.href).href;
        schema.textContent = JSON.stringify(json);
      } catch (_) {
        /* The static schema is already valid. */
      }
    }
  }

  function showToast(message) {
    const toast = $("[data-toast]");
    if (!toast) return;
    window.clearTimeout(toastTimer);
    toast.textContent = message;
    toast.classList.add("is-visible");
    toastTimer = window.setTimeout(() => toast.classList.remove("is-visible"), 3200);
  }

  function copyText(text, label) {
    const done = () => showToast(label || "Скопировано");
    if (navigator.clipboard && window.isSecureContext) {
      navigator.clipboard.writeText(text).then(done).catch(() => fallbackCopy(text, done));
    } else {
      fallbackCopy(text, done);
    }
  }

  function fallbackCopy(text, done) {
    const area = document.createElement("textarea");
    area.value = text;
    area.setAttribute("readonly", "");
    area.style.position = "fixed";
    area.style.opacity = "0";
    document.body.appendChild(area);
    area.select();
    try {
      document.execCommand("copy");
      done();
    } catch (_) {
      showToast("Не удалось скопировать — выдели хэш вручную");
    }
    area.remove();
  }

  function setupRelease() {
    const url = new URL("release.json", window.location.href);
    fetch(url.href, { cache: "no-store" })
      .then((response) => {
        if (!response.ok) throw new Error("No release manifest");
        return response.json();
      })
      .then(applyRelease)
      .catch(() => applyRelease(fallbackRelease));
  }

  function setupCopy() {
    $$("[data-copy-hash]").forEach((button) => {
      button.addEventListener("click", () => {
        copyText(release.sha256, "SHA-256 скопирован");
        const label = button.querySelector("span");
        if (label) {
          const original = label.textContent;
          label.textContent = "Скопировано";
          window.setTimeout(() => { label.textContent = original; }, 1800);
        }
      });
    });
  }

  function setupDownloads() {
    $$("[data-download]").forEach((link) => {
      link.addEventListener("click", () => {
        window.setTimeout(() => {
          showToast("Загрузка Swemory " + release.version + " · " + (release.sizeHuman || formatBytes(release.sizeBytes)));
        }, 450);
      });
    });
  }

  function setupHeader() {
    const header = $("[data-header]");
    if (!header) return;
    const onScroll = () => header.classList.toggle("is-scrolled", window.scrollY > 12);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
  }

  function setupDock() {
    const dock = $("[data-mobile-dock]");
    const hero = $(".hero");
    if (!dock || !hero) return;

    const update = () => {
      const threshold = hero.offsetTop + hero.offsetHeight - 140;
      const visible = window.innerWidth <= 700 && window.scrollY > threshold;
      dock.classList.toggle("is-visible", visible);
      dock.setAttribute("aria-hidden", visible ? "false" : "true");
    };
    update();
    window.addEventListener("scroll", update, { passive: true });
    window.addEventListener("resize", update, { passive: true });
  }

  function setupGallery() {
    const gallery = $("[data-gallery]");
    if (!gallery) return;
    const previous = $("[data-gallery-prev]");
    const next = $("[data-gallery-next]");
    const amount = () => {
      const item = gallery.querySelector(".gallery__item");
      return item ? item.getBoundingClientRect().width + 22 : gallery.clientWidth * 0.7;
    };
    const behavior = reducedMotion ? "auto" : "smooth";
    previous?.addEventListener("click", () => gallery.scrollBy({ left: -amount(), behavior }));
    next?.addEventListener("click", () => gallery.scrollBy({ left: amount(), behavior }));

    gallery.addEventListener("keydown", (event) => {
      if (event.key === "ArrowLeft") {
        event.preventDefault();
        gallery.scrollBy({ left: -amount(), behavior });
      }
      if (event.key === "ArrowRight") {
        event.preventDefault();
        gallery.scrollBy({ left: amount(), behavior });
      }
    });
  }

  function setupGrain() {
    const range = $("[data-grain-range]");
    const demo = $("[data-grain-demo]");
    const output = $("[data-grain-output]");
    if (!range || !demo) return;
    const apply = () => {
      const value = Number(range.value) / 100;
      demo.style.setProperty("--grain", value);
      if (output) output.textContent = range.value + "%";
    };
    range.addEventListener("input", apply);
    apply();
  }

  function setupReveal() {
    if (reducedMotion || !("IntersectionObserver" in window)) return;
    const targets = $$(".card, .step, .gallery__item, .camera-demo, .camera-copy, .download-panel, .download-strip, .wide-visual, .faq-list");
    if (!targets.length) return;

    targets.forEach((node, index) => {
      node.classList.add("reveal");
      node.style.transitionDelay = Math.min(index % 4, 3) * 55 + "ms";
    });

    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-in");
        observer.unobserve(entry.target);
      });
    }, { rootMargin: "0px 0px -8% 0px", threshold: 0.05 });

    targets.forEach((node) => observer.observe(node));
  }

  function init() {
    setupRelease();
    setupCopy();
    setupDownloads();
    setupHeader();
    setupDock();
    setupGallery();
    setupGrain();
    setupReveal();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", init, { once: true });
  } else {
    init();
  }
})();
