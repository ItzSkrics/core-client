// Ten poses for the launcher's 3D player. Calm on purpose: slow, small, eased motion.
// Every custom pose sets all the joints it uses, so blending between poses stays smooth.
(function () {
  const S = window.skinview3d;
  const PI = Math.PI;
  const ease = (k) => (k <= 0 ? 0 : k >= 1 ? 1 : k * k * (3 - 2 * k));

  /** Standing still, breathing: arms drift, weight shifts, head nods a touch. */
  function idleAt(player, t) {
    const sk = player.skin;
    const b = Math.sin(t * 1.6), w = Math.sin(t * 0.55);
    sk.rightArm.rotation.set(0.03 * Math.sin(t * 0.9), 0, -0.06 - 0.025 * b);
    sk.leftArm.rotation.set(-0.03 * Math.sin(t * 0.9), 0, 0.06 + 0.025 * b);
    sk.body.rotation.set(0, 0.02 * w, 0.012 * w);
    sk.head.rotation.set(0.03 * Math.sin(t * 0.7), 0, 0.01 * w);
    sk.rightLeg.rotation.set(0, 0, 0.012 * w);
    sk.leftLeg.rotation.set(0, 0, 0.012 * w);
    player.position.y = 0.12 * b;
  }
  const idle = () => new S.FunctionAnimation((p, t) => idleAt(p, t));

  function walk() {
    const a = new S.WalkingAnimation();
    a.speed = 0.75;
    a.headBobbing = false; // the head follows your mouse instead
    return a;
  }

  function run() {
    const a = new S.RunningAnimation();
    a.speed = 0.62;
    return a;
  }

  /** A relaxed wave with the right hand; the rest of you keeps breathing. */
  function wave() {
    return new S.FunctionAnimation((player, t) => {
      idleAt(player, t);
      const sk = player.skin;
      const up = ease(Math.min(1, t / 0.5));
      sk.rightArm.rotation.set(-0.15 * up, 0, -0.06 - 2.45 * up + 0.28 * up * Math.sin(t * 5.2));
      sk.head.rotation.z = 0.06 * up;
      sk.body.rotation.z = -0.02 * up;
    });
  }

  /** Easy two-step groove: sway, small bounce, loose arms. */
  function dance() {
    return new S.FunctionAnimation((player, t) => {
      const sk = player.skin;
      const b = t * 3.4, side = Math.sin(b * 0.5), bounce = 0.5 - 0.5 * Math.cos(b);
      player.position.y = bounce * 0.45;
      sk.body.rotation.set(0, side * 0.16, side * 0.04);
      sk.head.rotation.set(0.04 * bounce, -side * 0.12, side * 0.06);
      sk.rightArm.rotation.set(Math.sin(b) * 0.55, 0, -0.18 - 0.14 * Math.max(0, side));
      sk.leftArm.rotation.set(-Math.sin(b) * 0.55, 0, 0.18 + 0.14 * Math.max(0, -side));
      sk.rightLeg.rotation.set(-0.22 * Math.max(0, side), 0, 0.03);
      sk.leftLeg.rotation.set(-0.22 * Math.max(0, -side), 0, -0.03);
    });
  }

  /** Eases into the dab, holds it, eases out, breathes, again. */
  function dab() {
    return new S.FunctionAnimation((player, t) => {
      idleAt(player, t);
      const sk = player.skin;
      const c = t % 3.2;
      const k = c < 0.45 ? ease(c / 0.45) : c < 1.9 ? 1 : c < 2.4 ? 1 - ease((c - 1.9) / 0.5) : 0;
      const mix = (a, b) => a + (b - a) * k;
      sk.rightArm.rotation.set(mix(sk.rightArm.rotation.x, 0), 0, mix(sk.rightArm.rotation.z, -2.25));
      sk.leftArm.rotation.set(mix(sk.leftArm.rotation.x, -1.25), 0, mix(sk.leftArm.rotation.z, -1.15));
      sk.head.rotation.set(mix(sk.head.rotation.x, 0.5), -0.45 * k, mix(sk.head.rotation.z, 0.12));
      sk.body.rotation.y = mix(sk.body.rotation.y, -0.12);
    });
  }

  /** Arms up, a light hop now and then. */
  function victory() {
    return new S.FunctionAnimation((player, t) => {
      const sk = player.skin;
      const up = ease(Math.min(1, t / 0.6));
      const c = (t * 0.9) % 1;
      const air = c < 0.45 ? Math.sin((c / 0.45) * PI) : 0;
      player.position.y = air * 1.5 * up;
      const arms = (2.45 + 0.18 * air + 0.06 * Math.sin(t * 2.4)) * up;
      sk.rightArm.rotation.set(0, 0, -arms);
      sk.leftArm.rotation.set(0, 0, arms);
      sk.head.rotation.set(-0.2 * up - 0.08 * air, 0, 0);
      sk.body.rotation.set(-0.03 * air, 0, 0);
      sk.rightLeg.rotation.set(-0.2 * air, 0, 0.05 * air);
      sk.leftLeg.rotation.set(0.12 * air, 0, -0.05 * air);
    });
  }

  function fight() {
    const a = new S.HitAnimation();
    a.speed = 0.9;
    return a;
  }

  /** Crouches once and stays down (the stock one bobbed up and down). */
  function sneak() {
    const a = new S.CrouchAnimation();
    a.runOnce = true;
    a.showProgress = true;
    a.speed = 0.3;
    return a;
  }

  function fly() {
    const a = new S.FlyingAnimation();
    a.speed = 0.8;
    return a;
  }

  window.CORE_POSES = [
    { id: 'idle', name: 'Idle', make: idle },
    { id: 'walk', name: 'Walk', make: walk },
    { id: 'run', name: 'Run', make: run },
    { id: 'wave', name: 'Wave', make: wave },
    { id: 'dance', name: 'Dance', make: dance },
    { id: 'dab', name: 'Dab', make: dab },
    { id: 'victory', name: 'Victory', make: victory },
    { id: 'fight', name: 'Fight', make: fight, look: 0.4 },
    { id: 'sneak', name: 'Sneak', make: sneak, look: 0.6 },
    { id: 'fly', name: 'Fly', make: fly, look: 0 },
  ];
})();
