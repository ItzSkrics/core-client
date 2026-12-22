// Ten poses for the launcher's 3D player. Seven come with skinview3d; three are ours.
(function () {
  const S = window.skinview3d;
  const PI = Math.PI;

  function dab() {
    return new S.FunctionAnimation((player, t) => {
      const sk = player.skin;
      const hit = Math.min(1, (t % 2.4) / 0.25);           // snap into the dab, hold, repeat
      const k = 1 - Math.pow(1 - hit, 3);
      sk.rightArm.rotation.set(0, 0, -2.3 * k);            // right arm up and out
      sk.leftArm.rotation.set(-1.3 * k, 0, -1.2 * k);      // left arm across the face
      sk.head.rotation.set(0.55 * k, -0.5 * k, 0.15 * k);  // head into the elbow
      sk.body.rotation.set(0, -0.15 * k, 0);
      sk.rightLeg.rotation.set(0, 0, 0.12 * k);
      sk.leftLeg.rotation.set(0, 0, -0.06 * k);
    });
  }

  function dance() {
    return new S.FunctionAnimation((player, t) => {
      const sk = player.skin;
      const b = t * 4.2, side = Math.sin(b * 0.5), bounce = Math.abs(Math.sin(b));
      player.position.y = bounce * 0.9;
      sk.body.rotation.set(0, side * 0.25, side * 0.06);
      sk.head.rotation.set(-0.05 + bounce * 0.1, -side * 0.2, side * 0.08);
      sk.rightArm.rotation.set(Math.sin(b) * 1.1, 0, -0.35 - 0.25 * Math.max(0, side));
      sk.leftArm.rotation.set(-Math.sin(b) * 1.1, 0, 0.35 + 0.25 * Math.max(0, -side));
      sk.rightLeg.rotation.set(-0.35 * Math.max(0, side), 0, 0.05);
      sk.leftLeg.rotation.set(-0.35 * Math.max(0, -side), 0, -0.05);
    });
  }

  function victory() {
    return new S.FunctionAnimation((player, t) => {
      const sk = player.skin;
      const c = (t * 1.6) % 1;                              // one jump per cycle
      const air = Math.sin(Math.min(1, c / 0.6) * PI);
      player.position.y = air * 3.2;
      const up = 2.6 + 0.35 * air;
      sk.rightArm.rotation.set(0, 0, -up);
      sk.leftArm.rotation.set(0, 0, up);
      sk.head.rotation.set(-0.25 - 0.15 * air, 0, 0);
      sk.rightLeg.rotation.set(-0.4 * air, 0, 0.1 * air);
      sk.leftLeg.rotation.set(0.25 * air, 0, -0.1 * air);
      sk.body.rotation.set(-0.05 * air, 0, 0);
    });
  }

  function fight() {
    const a = new S.HitAnimation();
    a.speed = 1.6;
    return a;
  }

  window.CORE_POSES = [
    { id: 'idle', name: 'Idle', make: () => new S.IdleAnimation() },
    { id: 'walk', name: 'Walk', make: () => new S.WalkingAnimation() },
    { id: 'run', name: 'Run', make: () => new S.RunningAnimation() },
    { id: 'wave', name: 'Wave', make: () => new S.WaveAnimation() },
    { id: 'dance', name: 'Dance', make: dance },
    { id: 'dab', name: 'Dab', make: dab },
    { id: 'victory', name: 'Victory', make: victory },
    { id: 'fight', name: 'Fight', make: fight },
    { id: 'sneak', name: 'Sneak', make: () => new S.CrouchAnimation() },
    { id: 'fly', name: 'Fly', make: () => new S.FlyingAnimation() },
  ];
})();
