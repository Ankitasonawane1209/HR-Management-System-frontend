(() => {
    const root = document.documentElement;
    const button = document.querySelector('#theme-toggle');

    if (!button) return;

    let busy = false;

    function set(t) {
        root.dataset.theme = t;

        button.querySelector('.theme-symbol').textContent =
            t === 'dark' ? '☀' : '☾';

        button.querySelector('.theme-label').textContent =
            t === 'dark' ? 'Day mode' : 'Night mode';

        button.setAttribute('aria-pressed', String(t === 'dark'));

        try {
            localStorage.setItem('infocloud-theme', t);
        } catch (e) {}
    }

    set(root.dataset.theme === 'light' ? 'light' : 'dark');

    console.log('[InfoCloud] Animation controller loaded');

    button.addEventListener('click', () => {
        if (busy) return;

        const next = root.dataset.theme === 'dark'
            ? 'light' : 'dark';

        busy = true;
        button.disabled = true;

        function done() {
            busy = false;
            button.disabled = false;
        }

        // Sunrise animation
        if (next === 'light') {
            if (typeof window.InfoCloudDawn === 'function') {
                window.InfoCloudDawn(() => set(next), done);
            } else {
                set(next);
                done();
            }
            return;
        }

        // Bat swarm animation
        console.log('[InfoCloud] Bat swarm started');

        const c = document.createElement('canvas');
        c.id = 'bat-swarm';

        Object.assign(c.style, {
            position: 'fixed',
            top: '0',
            left: '0',
            width: '100vw',
            height: '100vh',
            zIndex: '2147483647',
            pointerEvents: 'none',
            display: 'block',
            opacity: '1'
        });

        document.body.appendChild(c);

        const ctx = c.getContext('2d');

        if (!ctx) {
            c.remove();
            set(next);
            done();
            return;
        }

        const w = innerWidth;
        const h = innerHeight;
        const d = Math.min(devicePixelRatio || 1, 2);

        c.width = w * d;
        c.height = h * d;

        ctx.scale(d, d);

        const bats = Array.from({ length: 260 }, () => ({
            delay: Math.random() * 0.36,
            offset: (Math.random() - 0.5) * h * 1.65,
            size: 14 + Math.pow(Math.random(), 2) * 160,
            phase: Math.random() * 7,
            speed: 0.85 + Math.random() * 0.45,
            spin: (Math.random() - 0.5) * 0.7
        }));

        let start = null;
        let flipped = false;

        function drawBat(x, y, s, angle, flap, alpha) {
            ctx.save();
            ctx.translate(x, y);
            ctx.rotate(angle);
            ctx.scale(s, s);

            ctx.globalAlpha = Math.max(0, Math.min(1, alpha));
            ctx.fillStyle = '#080b0e';
            ctx.strokeStyle = 'rgba(190,202,216,.75)';
            ctx.lineWidth = 0.018;

            ctx.beginPath();

            ctx.moveTo(0, -0.13);
            ctx.lineTo(-0.11, -0.32);
            ctx.lineTo(-0.15, -0.09);

            ctx.bezierCurveTo(
                -0.39, -0.33 * flap,
                -0.75, -0.46 * flap,
                -1, -0.22 * flap
            );

            ctx.quadraticCurveTo(-0.75, 0.02, -0.67, 0.34);
            ctx.quadraticCurveTo(-0.48, 0.05, -0.34, 0.43);
            ctx.quadraticCurveTo(-0.21, 0.17, 0, 0.44);
            ctx.quadraticCurveTo(0.21, 0.17, 0.34, 0.43);
            ctx.quadraticCurveTo(0.48, 0.05, 0.67, 0.34);
            ctx.quadraticCurveTo(0.75, 0.02, 1, -0.22 * flap);

            ctx.bezierCurveTo(
                0.75, -0.46 * flap,
                0.39, -0.33 * flap,
                0.15, -0.09
            );

            ctx.lineTo(0.11, -0.32);
            ctx.closePath();

            ctx.fill();
            ctx.stroke();
            ctx.restore();
        }

        function frame(now) {
            if (start === null) start = now;

            const t = Math.min((now - start) / 2300, 1);

            ctx.clearRect(0, 0, w, h);

            const veil = Math.pow(
                Math.max(0, Math.sin(Math.PI * t)), 5
            ) * 0.72;

            ctx.fillStyle = `rgba(6,9,11,${veil})`;
            ctx.fillRect(0, 0, w, h);

            if (t >= 0.49 && !flipped) {
                set(next);
                flipped = true;
            }

            for (const b of bats) {
                const q = (t - b.delay + 0.09) * b.speed / 0.75;

                if (q < 0 || q > 1.2) continue;

                const x = -w * 0.35 + q * w * 1.65;

                const y = h * 1.05 - q * h * 1.15
                    + b.offset
                    + Math.sin(q * 12 + b.phase) * 28;

                drawBat(
                    x,
                    y,
                    b.size * (0.55 + q * 0.8),
                    -0.38 + b.spin,
                    1 + Math.sin(t * 68 + b.phase) * 0.75,
                    Math.min(1, q * 9, (1.2 - q) * 9)
                    * Math.min(1, (1 - t) * 12)
                );
            }

            if (t < 1) {
                requestAnimationFrame(frame);
            } else {
                if (!flipped) set(next);

                c.remove();
                done();
            }
        }

        requestAnimationFrame(frame);
    });
})();