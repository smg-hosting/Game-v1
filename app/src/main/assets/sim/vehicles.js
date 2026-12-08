import * as THREE from 'three';
import { createBoxLogoTexture, createPlateTexture } from './textures.js';

const VEHICLE_SPECS = {
  honda_cb: { type: 'bike', sporty: 0.35, scale: 1.0, defaultColor: '#dc2626' },
  pulsar_150: { type: 'bike', sporty: 0.55, scale: 1.02, defaultColor: '#1e293b' },
  dhaka_scooter: { type: 'scooter', sporty: 0.2, scale: 0.96, defaultColor: '#0284c7' },
  xtreme_160r: { type: 'bike', sporty: 0.78, scale: 1.04, defaultColor: '#e11d48' },
  yamaha_fz: { type: 'bike', sporty: 0.72, scale: 1.04, defaultColor: '#2563eb' },
  r15_v4: { type: 'sport', sporty: 1.0, scale: 1.06, defaultColor: '#1d4ed8' },
  gixxer_sf: { type: 'sport', sporty: 0.92, scale: 1.05, defaultColor: '#65a30d' },
  delivery_van: { type: 'van', sporty: 0.4, scale: 1.0, defaultColor: '#f8fafc' },
  pickup_truck: { type: 'pickup', sporty: 0.45, scale: 1.0, defaultColor: '#0f766e' },
  mini_truck: { type: 'truck', sporty: 0.3, scale: 1.0, defaultColor: '#f59e0b' },
};

export function createPlayerRig(config = {}) {
  const root = new THREE.Group();
  const leanGroup = new THREE.Group();
  root.add(leanGroup);

  const plateTex = createPlateTexture();
  const boxTex = createBoxLogoTexture(config.boxColor || '#ea580c', 'Delivery');

  const refs = {
    root,
    leanGroup,
    wheels: [],
    paintMeshes: [],
    rimMeshes: [],
    decalMeshes: [],
    riderJacketMeshes: [],
    riderHelmetMeshes: [],
    deliveryBoxMesh: null,
    headlightSpot: null,
    headlightMesh: null,
    tailLightMat: null,
    exhaustMesh: null,
    windscreenMesh: null,
    plateTex,
    boxTex,
    type: 'bike',
  };

  rebuildVehicleModel(refs, config);
  return refs;
}

export function rebuildVehicleModel(refs, config = {}) {
  while (refs.leanGroup.children.length > 0) {
    refs.leanGroup.remove(refs.leanGroup.children[0]);
  }
  refs.wheels = [];
  refs.paintMeshes = [];
  refs.rimMeshes = [];
  refs.decalMeshes = [];
  refs.riderJacketMeshes = [];
  refs.riderHelmetMeshes = [];

  const vehicleId = config.vehicleId || 'xtreme_160r';
  const spec = VEHICLE_SPECS[vehicleId] || VEHICLE_SPECS.xtreme_160r;
  refs.type = spec.type;

  const paintColor = new THREE.Color(config.paintColor || spec.defaultColor);
  const rimColor = new THREE.Color(config.wheelColor || '#e2e8f0');
  const decalColor = new THREE.Color(config.decalColor || '#fbbf24');
  const jacketColor = new THREE.Color(config.outfitColor || '#dc2626');
  const helmetColor = new THREE.Color(config.helmetColor || '#ef4444');
  const boxColorHex = config.boxColor || '#ea580c';
  const boxStyle = config.boxStyle || 'standard';
  const accessory = config.accessory || 'none';
  const packageAttached = Boolean(config.packageAttached);

  const paintMat = new THREE.MeshStandardMaterial({
    color: paintColor,
    metalness: 0.55,
    roughness: 0.24,
  });
  const darkMetalMat = new THREE.MeshStandardMaterial({
    color: '#1e2430',
    metalness: 0.72,
    roughness: 0.35,
  });
  const chromeMat = new THREE.MeshStandardMaterial({
    color: '#d8dee9',
    metalness: 0.9,
    roughness: 0.16,
  });
  const rubberMat = new THREE.MeshStandardMaterial({
    color: '#11141a',
    metalness: 0.08,
    roughness: 0.85,
  });
  const rimMat = new THREE.MeshStandardMaterial({
    color: rimColor,
    metalness: 0.78,
    roughness: 0.25,
  });
  const decalMat = new THREE.MeshStandardMaterial({
    color: decalColor,
    metalness: 0.35,
    roughness: 0.3,
  });
  const tailMat = new THREE.MeshStandardMaterial({
    color: '#ff2424',
    emissive: '#d10000',
    emissiveIntensity: 1.1,
    roughness: 0.2,
  });
  refs.tailLightMat = tailMat;

  if (spec.type === 'van' || spec.type === 'pickup' || spec.type === 'truck') {
    buildFourWheeler(refs, spec.type, paintMat, darkMetalMat, rubberMat, rimMat, tailMat, chromeMat, boxColorHex, packageAttached);
    return;
  }

  // Two-wheeler motorcycle / scooter
  const wheelRadius = spec.type === 'scooter' ? 0.27 : 0.34;
  const wheelBase = spec.type === 'scooter' ? 1.28 : 1.46;

  function makeWheel(zPos) {
    const wg = new THREE.Group();
    wg.position.set(0, wheelRadius, zPos);

    const tire = new THREE.Mesh(
      new THREE.TorusGeometry(wheelRadius * 0.76, wheelRadius * 0.24, 12, 24),
      rubberMat
    );
    tire.rotation.y = Math.PI / 2;
    tire.castShadow = true;
    wg.add(tire);

    const rim = new THREE.Mesh(
      new THREE.CylinderGeometry(wheelRadius * 0.56, wheelRadius * 0.56, 0.11, 16),
      rimMat
    );
    rim.rotation.z = Math.PI / 2;
    wg.add(rim);
    refs.rimMeshes.push(rim);

    const disc = new THREE.Mesh(
      new THREE.CylinderGeometry(wheelRadius * 0.4, wheelRadius * 0.4, 0.14, 14),
      chromeMat
    );
    disc.rotation.z = Math.PI / 2;
    wg.add(disc);

    refs.leanGroup.add(wg);
    refs.wheels.push(wg);
  }

  makeWheel(wheelBase * 0.5); // front (+Z)
  makeWheel(-wheelBase * 0.5); // rear (-Z)

  // Frame & Engine Block
  const engine = new THREE.Mesh(new THREE.BoxGeometry(0.32, 0.34, 0.52), darkMetalMat);
  engine.position.set(0, wheelRadius + 0.12, 0.02);
  engine.castShadow = true;
  refs.leanGroup.add(engine);

  // Exhaust Pipe
  const exhaustMat = accessory === 'sport_exhaust'
    ? new THREE.MeshStandardMaterial({ color: '#f59e0b', metalness: 0.9, roughness: 0.15 })
    : chromeMat;
  const exhaust = new THREE.Mesh(new THREE.CylinderGeometry(0.055, 0.045, 0.72, 12), exhaustMat);
  exhaust.rotation.x = Math.PI / 2 - 0.18;
  exhaust.position.set(0.22, wheelRadius + 0.08, -0.38);
  exhaust.castShadow = true;
  refs.leanGroup.add(exhaust);

  // Front Fork
  const forkMat = spec.sporty > 0.7 ? new THREE.MeshStandardMaterial({ color: '#f59e0b', metalness: 0.8, roughness: 0.2 }) : chromeMat;
  [-0.1, 0.1].forEach((xOff) => {
    const fork = new THREE.Mesh(new THREE.CylinderGeometry(0.028, 0.028, 0.72, 10), forkMat);
    fork.position.set(xOff, wheelRadius + 0.3, wheelBase * 0.42);
    fork.rotation.x = -0.34;
    refs.leanGroup.add(fork);
  });

  // Fuel Tank / Fairing / Scooter Body
  if (spec.type === 'scooter') {
    const body = new THREE.Mesh(new THREE.BoxGeometry(0.42, 0.42, 1.15), paintMat);
    body.position.set(0, wheelRadius + 0.25, -0.08);
    body.castShadow = true;
    refs.leanGroup.add(body);
    refs.paintMeshes.push(body);
  } else {
    const tank = new THREE.Mesh(new THREE.BoxGeometry(0.38, 0.28, 0.56), paintMat);
    tank.position.set(0, wheelRadius + 0.48, 0.16);
    tank.castShadow = true;
    refs.leanGroup.add(tank);
    refs.paintMeshes.push(tank);

    // Racing decal stripe
    const stripe = new THREE.Mesh(new THREE.BoxGeometry(0.4, 0.07, 0.46), decalMat);
    stripe.position.set(0, wheelRadius + 0.49, 0.16);
    refs.leanGroup.add(stripe);
    refs.decalMeshes.push(stripe);

    if (spec.type === 'sport') {
      const fairing = new THREE.Mesh(new THREE.BoxGeometry(0.44, 0.36, 0.54), paintMat);
      fairing.position.set(0, wheelRadius + 0.34, 0.42);
      fairing.castShadow = true;
      refs.leanGroup.add(fairing);
      refs.paintMeshes.push(fairing);
    }
  }

  // Seat
  const seat = new THREE.Mesh(
    new THREE.BoxGeometry(0.32, 0.12, 0.62),
    new THREE.MeshStandardMaterial({ color: '#111827', roughness: 0.75 })
  );
  seat.position.set(0, wheelRadius + 0.42, -0.26);
  refs.leanGroup.add(seat);

  // Handlebars & Mirrors
  const bar = new THREE.Mesh(new THREE.CylinderGeometry(0.02, 0.02, 0.68, 8), darkMetalMat);
  bar.rotation.z = Math.PI / 2;
  bar.position.set(0, wheelRadius + 0.66, wheelBase * 0.34);
  refs.leanGroup.add(bar);

  // Headlight Cowl + Lens + SpotLight
  const cowl = new THREE.Mesh(new THREE.BoxGeometry(0.28, 0.24, 0.24), paintMat);
  cowl.position.set(0, wheelRadius + 0.55, wheelBase * 0.45);
  refs.leanGroup.add(cowl);
  refs.paintMeshes.push(cowl);

  const lensMat = new THREE.MeshStandardMaterial({
    color: '#ffffff',
    emissive: '#fef9c3',
    emissiveIntensity: 2.0,
  });
  const lens = new THREE.Mesh(new THREE.BoxGeometry(0.2, 0.12, 0.06), lensMat);
  lens.position.set(0, wheelRadius + 0.55, wheelBase * 0.56);
  refs.leanGroup.add(lens);
  refs.headlightMesh = lens;

  const spot = new THREE.SpotLight('#fffbeb', 3.5, 42, Math.PI / 5, 0.45, 1.3);
  spot.position.set(0, wheelRadius + 0.58, wheelBase * 0.55);
  const target = new THREE.Object3D();
  target.position.set(0, 0.1, 14);
  refs.leanGroup.add(target);
  spot.target = target;
  refs.leanGroup.add(spot);
  refs.headlightSpot = spot;

  if (accessory === 'windscreen' || spec.type === 'sport') {
    const shield = new THREE.Mesh(
      new THREE.BoxGeometry(0.28, 0.24, 0.04),
      new THREE.MeshStandardMaterial({ color: '#93c5fd', transparent: true, opacity: 0.45, roughness: 0.1 })
    );
    shield.position.set(0, wheelRadius + 0.72, wheelBase * 0.44);
    shield.rotation.x = -0.55;
    refs.leanGroup.add(shield);
  }

  // Tail Light & Bangladeshi Number Plate
  const tail = new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.08, 0.06), tailMat);
  tail.position.set(0, wheelRadius + 0.4, -wheelBase * 0.54);
  refs.leanGroup.add(tail);

  const plate = new THREE.Mesh(
    new THREE.PlaneGeometry(0.24, 0.12),
    new THREE.MeshBasicMaterial({ map: refs.plateTex })
  );
  plate.position.set(0, wheelRadius + 0.25, -wheelBase * 0.58);
  plate.rotation.y = Math.PI;
  refs.leanGroup.add(plate);

  // Delivery Box on Rear Rack
  if (boxStyle !== 'none') {
    const boxSize = boxStyle === 'premium' ? [0.54, 0.46, 0.5] : boxStyle === 'insulated' ? [0.5, 0.42, 0.46] : [0.46, 0.38, 0.42];
    refs.boxTex = createBoxLogoTexture(boxColorHex, boxStyle === 'premium' ? 'Pro Express' : 'Delivery');
    const boxMat = new THREE.MeshStandardMaterial({
      map: refs.boxTex,
      roughness: boxStyle === 'premium' ? 0.22 : 0.45,
      metalness: boxStyle === 'premium' ? 0.25 : 0.08,
    });
    const box = new THREE.Mesh(new THREE.BoxGeometry(...boxSize), boxMat);
    box.position.set(0, wheelRadius + 0.65, -0.62);
    box.castShadow = true;
    refs.leanGroup.add(box);
    refs.deliveryBoxMesh = box;

    // Package parcel glow/parcel topper when carrying an order
    if (packageAttached) {
      const parcel = new THREE.Mesh(
        new THREE.BoxGeometry(0.32, 0.18, 0.28),
        new THREE.MeshStandardMaterial({ color: '#d97706', roughness: 0.7 })
      );
      parcel.position.set(0, wheelRadius + 0.94, -0.62);
      parcel.castShadow = true;
      refs.leanGroup.add(parcel);
    }
  }

  // Articulated Rider Character
  const riderGroup = new THREE.Group();
  riderGroup.position.set(0, wheelRadius + 0.48, -0.14);

  const pantsMat = new THREE.MeshStandardMaterial({ color: '#1f2937', roughness: 0.8 });
  const jacketMat = new THREE.MeshStandardMaterial({ color: jacketColor, roughness: 0.55 });
  const reflectiveMat = new THREE.MeshStandardMaterial({ color: '#cbd5e1', metalness: 0.5, roughness: 0.3 });
  const helmetMat = new THREE.MeshStandardMaterial({ color: helmetColor, metalness: 0.45, roughness: 0.2 });

  const torso = new THREE.Mesh(new THREE.BoxGeometry(0.36, 0.48, 0.24), jacketMat);
  torso.position.set(0, 0.26, 0.04);
  torso.rotation.x = spec.type === 'sport' ? 0.38 : 0.18;
  torso.castShadow = true;
  riderGroup.add(torso);
  refs.riderJacketMeshes.push(torso);

  const stripeBelt = new THREE.Mesh(new THREE.BoxGeometry(0.37, 0.07, 0.25), reflectiveMat);
  stripeBelt.position.set(0, 0.18, 0.03);
  stripeBelt.rotation.x = torso.rotation.x;
  riderGroup.add(stripeBelt);

  // Arms reaching handlebars
  [-0.22, 0.22].forEach((xArm) => {
    const arm = new THREE.Mesh(new THREE.BoxGeometry(0.11, 0.38, 0.11), jacketMat);
    arm.position.set(xArm, 0.28, 0.24);
    arm.rotation.x = 1.05;
    riderGroup.add(arm);
  });

  // Legs
  [-0.17, 0.17].forEach((xLeg) => {
    const leg = new THREE.Mesh(new THREE.BoxGeometry(0.13, 0.42, 0.13), pantsMat);
    leg.position.set(xLeg, -0.14, 0.14);
    leg.rotation.x = -0.35;
    riderGroup.add(leg);
  });

  // Helmet + Visor
  const head = new THREE.Mesh(new THREE.SphereGeometry(0.155, 16, 14), helmetMat);
  head.position.set(0, 0.58, 0.13);
  head.castShadow = true;
  riderGroup.add(head);
  refs.riderHelmetMeshes.push(head);

  const visor = new THREE.Mesh(
    new THREE.BoxGeometry(0.22, 0.09, 0.14),
    new THREE.MeshStandardMaterial({ color: '#090d16', metalness: 0.9, roughness: 0.08 })
  );
  visor.position.set(0, 0.58, 0.23);
  riderGroup.add(visor);

  refs.leanGroup.add(riderGroup);
}

function buildFourWheeler(refs, type, paintMat, darkMat, rubberMat, rimMat, tailMat, chromeMat, boxColorHex, packageAttached) {
  const wheelRadius = 0.38;
  const halfW = type === 'truck' ? 0.95 : 0.85;
  const frontZ = type === 'truck' ? 1.45 : 1.3;
  const rearZ = type === 'truck' ? -1.45 : -1.3;

  [[ -halfW, frontZ ], [ halfW, frontZ ], [ -halfW, rearZ ], [ halfW, rearZ ]].forEach(([x, z]) => {
    const wg = new THREE.Group();
    wg.position.set(x, wheelRadius, z);
    const tire = new THREE.Mesh(new THREE.CylinderGeometry(wheelRadius, wheelRadius, 0.24, 18), rubberMat);
    tire.rotation.z = Math.PI / 2;
    tire.castShadow = true;
    wg.add(tire);
    const rim = new THREE.Mesh(new THREE.CylinderGeometry(wheelRadius * 0.55, wheelRadius * 0.55, 0.26, 12), rimMat);
    rim.rotation.z = Math.PI / 2;
    wg.add(rim);
    refs.leanGroup.add(wg);
    refs.wheels.push(wg);
  });

  // Chassis
  const chassis = new THREE.Mesh(new THREE.BoxGeometry(1.75, 0.35, 3.8), darkMat);
  chassis.position.set(0, 0.5, 0);
  chassis.castShadow = true;
  refs.leanGroup.add(chassis);

  // Cab
  const cab = new THREE.Mesh(new THREE.BoxGeometry(1.72, 1.05, 1.35), paintMat);
  cab.position.set(0, 1.15, 0.95);
  cab.castShadow = true;
  refs.leanGroup.add(cab);

  // Windshield
  const glass = new THREE.Mesh(
    new THREE.BoxGeometry(1.56, 0.52, 0.08),
    new THREE.MeshStandardMaterial({ color: '#1e293b', metalness: 0.85, roughness: 0.1 })
  );
  glass.position.set(0, 1.28, 1.62);
  refs.leanGroup.add(glass);

  // Cargo Area
  const cargoTex = createBoxLogoTexture(boxColorHex, 'BD Logistics');
  const cargoMat = type === 'pickup'
    ? paintMat
    : new THREE.MeshStandardMaterial({ map: cargoTex, roughness: 0.4 });
  const cargoH = type === 'pickup' ? 0.55 : 1.42;
  const cargo = new THREE.Mesh(new THREE.BoxGeometry(1.76, cargoH, 2.2), cargoMat);
  cargo.position.set(0, 0.68 + cargoH * 0.5, -0.82);
  cargo.castShadow = true;
  refs.leanGroup.add(cargo);

  if (packageAttached && type === 'pickup') {
    const parcel = new THREE.Mesh(
      new THREE.BoxGeometry(0.85, 0.55, 0.9),
      new THREE.MeshStandardMaterial({ color: '#d97706', roughness: 0.7 })
    );
    parcel.position.set(0, 1.22, -0.82);
    refs.leanGroup.add(parcel);
  }

  // Headlights & Taillights
  [-0.6, 0.6].forEach((x) => {
    const hl = new THREE.Mesh(
      new THREE.BoxGeometry(0.26, 0.16, 0.08),
      new THREE.MeshStandardMaterial({ color: '#fff', emissive: '#fef08a', emissiveIntensity: 2 })
    );
    hl.position.set(x, 0.75, 1.88);
    refs.leanGroup.add(hl);

    const tl = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.14, 0.08), tailMat);
    tl.position.set(x, 0.65, -1.92);
    refs.leanGroup.add(tl);
  });

  const spot = new THREE.SpotLight('#fffbeb', 4.0, 52, Math.PI / 4.5, 0.45, 1.2);
  spot.position.set(0, 0.85, 1.9);
  const target = new THREE.Object3D();
  target.position.set(0, 0.1, 16);
  refs.leanGroup.add(target);
  spot.target = target;
  refs.leanGroup.add(spot);
  refs.headlightSpot = spot;
}
