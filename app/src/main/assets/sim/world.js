import * as THREE from 'three';
import {
  createBuildingTexture,
  createGrassTexture,
  createRoadTexture,
  createSignTexture,
} from './textures.js';

export const WORLD_LOCATIONS = [
  { id: 'delivery_hub', name: 'Delivery Hub HQ', area: 'Dhaka City', x: 0, z: 0, type: 'hub' },
  { id: 'bengali_restaurant', name: 'Bangladeshi Restaurant', area: 'Dhaka City', x: -58, z: -72, type: 'pickup' },
  { id: 'uttara_house', name: 'House No. 24, Uttara', area: 'Dhaka City', x: 110, z: -220, type: 'drop' },
  { id: 'ulia_bazar', name: 'Ulia Bazar', area: 'Local Bazaar', x: -240, z: -30, type: 'pickup' },
  { id: 'jamalpur_sadar', name: 'Jamalpur Sadar', area: 'Highway', x: 20, z: -360, type: 'drop' },
  { id: 'gulshan_pharma', name: 'Gulshan Pharmacy', area: 'Dhaka City', x: 120, z: -60, type: 'pickup' },
  { id: 'dhanmondi_mart', name: 'Dhanmondi Mart', area: 'Local Bazaar', x: -210, z: 120, type: 'drop' },
  { id: 'village_haat', name: 'Sonar Bangla Village Haat', area: 'Village Area', x: -260, z: 290, type: 'pickup' },
  { id: 'green_pond_home', name: 'Pukur Par Homestead', area: 'Village Area', x: -160, z: 360, type: 'drop' },
  { id: 'tejgaon_warehouse', name: 'Tejgaon Logistics Depot', area: 'Industrial Area', x: 260, z: -90, type: 'pickup' },
  { id: 'gazipur_factory', name: 'Gazipur Garments Gate', area: 'Industrial Area', x: 320, z: 60, type: 'drop' },
  { id: 'sadarghat_pier', name: 'Sadarghat River Terminal', area: 'Riverside', x: 220, z: 290, type: 'drop' },
];

export const SERVICE_STATIONS = [
  { id: 'fuel_dhaka', name: 'Padma Fuel Station', type: 'fuel', x: 34, z: -135 },
  { id: 'fuel_highway', name: 'Highway Petrol Pump', type: 'fuel', x: -34, z: -320 },
  { id: 'fuel_village', name: 'Bazaar Fuel Point', type: 'fuel', x: -220, z: 185 },
  { id: 'repair_dhaka', name: 'Dhaka Bike Care', type: 'repair', x: -38, z: 95 },
  { id: 'repair_industrial', name: 'Tejgaon Service Bay', type: 'repair', x: 225, z: -15 },
  { id: 'repair_riverside', name: 'Bridge Workshop', type: 'repair', x: 145, z: 225 },
];

// Road spine lines for traffic & visual road mesh generation
export const ROAD_LINES = [
  // Primary N-S & E-W Dhaka Spine + Highway
  { x1: 0, z1: -480, x2: 0, z2: 460, width: 18 },
  { x1: -420, z1: 0, x2: 420, z2: 0, width: 18 },
  // Ring / District connectors
  { x1: -220, z1: -260, x2: 220, z2: -260, width: 15 },
  { x1: -220, z1: 220, x2: 320, z2: 220, width: 15 },
  { x1: -220, z1: -260, x2: -220, z2: 380, width: 15 },
  { x1: 220, z1: -260, x2: 220, z2: 340, width: 15 },
  // Village & Industrial Spurs
  { x1: -360, z1: 300, x2: 0, z2: 300, width: 13 },
  { x1: 220, z1: -90, x2: 380, z2: -90, width: 14 },
  { x1: 0, z1: -360, x2: 220, z2: -360, width: 14 },
];

export function createWorld(scene) {
  const worldGroup = new THREE.Group();
  const showroomGroup = new THREE.Group();
  showroomGroup.visible = false;
  scene.add(worldGroup);
  scene.add(showroomGroup);

  const colliders = [];
  const streetLampLights = [];

  const roadTexDry = createRoadTexture(false);
  const roadTexWet = createRoadTexture(true);
  const roadMat = new THREE.MeshStandardMaterial({
    map: roadTexDry,
    roughness: 0.78,
    metalness: 0.08,
  });

  // Ground terrain
  const grassTex = createGrassTexture();
  const ground = new THREE.Mesh(
    new THREE.PlaneGeometry(1400, 1400),
    new THREE.MeshStandardMaterial({ map: grassTex, roughness: 0.94 })
  );
  ground.rotation.x = -Math.PI / 2;
  ground.receiveShadow = true;
  worldGroup.add(ground);

  // Build Road Network
  ROAD_LINES.forEach((r) => {
    const dx = r.x2 - r.x1;
    const dz = r.z2 - r.z1;
    const len = Math.hypot(dx, dz) + r.width * 0.5;
    const cx = (r.x1 + r.x2) * 0.5;
    const cz = (r.z1 + r.z2) * 0.5;
    const angle = Math.atan2(dx, dz);

    const tex = roadTexDry.clone();
    tex.needsUpdate = true;
    tex.repeat.set(1, Math.max(1, Math.round(len / 22)));
    const mat = roadMat.clone();
    mat.map = tex;

    const road = new THREE.Mesh(new THREE.PlaneGeometry(r.width, len), mat);
    road.rotation.x = -Math.PI / 2;
    road.rotation.z = -angle;
    road.position.set(cx, 0.03, cz);
    road.receiveShadow = true;
    road.userData.isRoad = true;
    road.userData.baseRepeatY = Math.max(1, Math.round(len / 22));
    worldGroup.add(road);
  });

  // Riverside Water + Bridge + Boats (South-East)
  const river = new THREE.Mesh(
    new THREE.PlaneGeometry(420, 190),
    new THREE.MeshStandardMaterial({
      color: '#0d4f6b',
      roughness: 0.16,
      metalness: 0.65,
    })
  );
  river.rotation.x = -Math.PI / 2;
  river.position.set(250, 0.05, 340);
  worldGroup.add(river);

  // Village Pond (South-West)
  const pond = new THREE.Mesh(
    new THREE.CircleGeometry(36, 24),
    new THREE.MeshStandardMaterial({ color: '#0e5a6f', roughness: 0.14, metalness: 0.55 })
  );
  pond.rotation.x = -Math.PI / 2;
  pond.position.set(-140, 0.05, 390);
  worldGroup.add(pond);

  // Steel Truss Bridge over River at x = 220, z = 250..340
  const bridgeDeck = new THREE.Mesh(
    new THREE.BoxGeometry(18, 0.7, 92),
    new THREE.MeshStandardMaterial({ color: '#334155', roughness: 0.7 })
  );
  bridgeDeck.position.set(220, 0.55, 295);
  worldGroup.add(bridgeDeck);
  [-8.5, 8.5].forEach((xOff) => {
    const rail = new THREE.Mesh(
      new THREE.BoxGeometry(0.6, 2.2, 92),
      new THREE.MeshStandardMaterial({ color: '#dc2626', metalness: 0.5, roughness: 0.4 })
    );
    rail.position.set(220 + xOff, 1.8, 295);
    worldGroup.add(rail);
  });

  // Wooden Country Boats on River
  [180, 310, 360].forEach((bx, idx) => {
    const boat = new THREE.Mesh(
      new THREE.BoxGeometry(3.2, 1.0, 9.5),
      new THREE.MeshStandardMaterial({ color: idx % 2 === 0 ? '#78350f' : '#92400e', roughness: 0.85 })
    );
    boat.position.set(bx, 0.4, 340 + (idx % 2 === 0 ? -24 : 28));
    boat.rotation.y = 0.4;
    worldGroup.add(boat);
  });

  // National Martyrs' Memorial Monument Landmark (Savar / Dhaka horizon spire)
  const memorialGroup = new THREE.Group();
  memorialGroup.position.set(0, 0, -490);
  for (let i = 0; i < 7; i++) {
    const h = 38 + i * 9;
    const w = 44 - i * 4.5;
    const spire = new THREE.Mesh(
      new THREE.ConeGeometry(w * 0.45, h, 4),
      new THREE.MeshStandardMaterial({ color: '#e2e8f0', roughness: 0.45 })
    );
    spire.position.set(0, h * 0.5, i * 3.5);
    spire.rotation.y = Math.PI / 4;
    memorialGroup.add(spire);
  }
  worldGroup.add(memorialGroup);

  // Flagship Delivery Hub Building near (28, -22)
  const hubBuilding = new THREE.Mesh(
    new THREE.BoxGeometry(26, 9, 18),
    new THREE.MeshStandardMaterial({ color: '#1e293b', roughness: 0.5 })
  );
  hubBuilding.position.set(32, 4.5, -24);
  hubBuilding.castShadow = true;
  hubBuilding.receiveShadow = true;
  worldGroup.add(hubBuilding);
  colliders.push({ x: 32, z: -24, hw: 13.5, hd: 9.5 });

  const hubSign = new THREE.Mesh(
    new THREE.PlaneGeometry(22, 5.5),
    new THREE.MeshBasicMaterial({ map: createSignTexture('Delivery Hub', 'Pick Up • Deliver • Earn', '#111827', '#facc15') })
  );
  hubSign.position.set(32, 7.2, -14.8);
  worldGroup.add(hubSign);

  // Bangladeshi Restaurant ("বাঙালী রেস্টুরেন্ট") at (-62, -78)
  const restBuilding = new THREE.Mesh(
    new THREE.BoxGeometry(20, 8, 16),
    new THREE.MeshStandardMaterial({ color: '#991b1b', roughness: 0.6 })
  );
  restBuilding.position.set(-62, 4, -82);
  restBuilding.castShadow = true;
  worldGroup.add(restBuilding);
  colliders.push({ x: -62, z: -82, hw: 10.5, hd: 8.5 });

  const restSign = new THREE.Mesh(
    new THREE.PlaneGeometry(18, 4.5),
    new THREE.MeshBasicMaterial({ map: createSignTexture('বাঙালী রেস্টুরেন্ট', 'Bangladeshi Restaurant', '#b91c1c', '#ffffff') })
  );
  restSign.position.set(-62, 6.2, -73.8);
  worldGroup.add(restSign);

  // Overhead Highway Gantries ("জামালপুর ↑" & "উলিয়া বাজার")
  [
    { x: 0, z: -165, title: 'জামালপুর ↑', sub: 'উলিয়া বাজার • ঢাকা সিটি', bg: '#14532d' },
    { x: 0, z: -310, title: 'ঢাকা হাইওয়ে ↑', sub: 'উত্তরা • গাজীপুর', bg: '#7f1d1d' },
  ].forEach((g) => {
    const bar = new THREE.Mesh(
      new THREE.BoxGeometry(22, 0.9, 0.9),
      new THREE.MeshStandardMaterial({ color: '#94a3b8', metalness: 0.7 })
    );
    bar.position.set(g.x, 7.6, g.z);
    worldGroup.add(bar);
    [-10.5, 10.5].forEach((px) => {
      const post = new THREE.Mesh(
        new THREE.CylinderGeometry(0.32, 0.36, 7.8, 8),
        new THREE.MeshStandardMaterial({ color: '#64748b', metalness: 0.6 })
      );
      post.position.set(g.x + px, 3.9, g.z);
      worldGroup.add(post);
    });
    const board = new THREE.Mesh(
      new THREE.PlaneGeometry(16, 3.8),
      new THREE.MeshBasicMaterial({ map: createSignTexture(g.title, g.sub, g.bg, '#ffffff') })
    );
    board.position.set(g.x, 8.2, g.z + 0.52);
    worldGroup.add(board);
  });

  // Procedural Dhaka Multi-Story Buildings & Shopfronts
  const buildingConfigs = [
    { base: '#cbd5e1', win: '#38bdf8', acc: '#e11d48' }, // bKash-like pink/red shopfront
    { base: '#fde68a', win: '#1e293b', acc: '#ea580c' }, // Nagad-like orange shopfront
    { base: '#d1fae5', win: '#0f172a', acc: '#059669' }, // Pharmacy green
    { base: '#e2e8f0', win: '#60a5fa', acc: '#2563eb' }, // Modern Dhaka tower
    { base: '#fecdd3', win: '#334155', acc: '#7c3aed' },
  ];
  const bMats = buildingConfigs.map((c) =>
    new THREE.MeshStandardMaterial({ map: createBuildingTexture(c.base, c.win, c.acc), roughness: 0.78 })
  );

  const blocks = [
    // Dhaka City Core
    [-42, -32, 16, 22, 14], [74, -45, 18, 28, 16], [-48, 45, 18, 24, 16], [42, 48, 16, 20, 14],
    [-95, -35, 20, 32, 18], [105, -110, 22, 36, 18], [-98, -145, 20, 26, 18], [98, 95, 22, 30, 20],
    [-110, 105, 18, 22, 18], [135, -185, 20, 28, 16], [-135, -190, 22, 24, 16],
    // Local Bazaar Stalls
    [-255, -75, 14, 9, 16], [-255, 45, 14, 8, 18], [-185, -75, 14, 10, 16], [-185, 75, 14, 9, 16],
    [-265, 155, 16, 11, 14],
    // Industrial Warehouses
    [265, -45, 28, 14, 24], [325, -45, 30, 16, 24], [275, -155, 26, 13, 22], [315, 115, 28, 15, 26],
  ];

  blocks.forEach(([x, z, w, h, d], idx) => {
    const m = bMats[idx % bMats.length];
    const b = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), m);
    b.position.set(x, h * 0.5, z);
    b.castShadow = true;
    b.receiveShadow = true;
    worldGroup.add(b);
    colliders.push({ x, z, hw: w * 0.5 + 0.6, hd: d * 0.5 + 0.6 });
  });

  // Village Area Rural Houses & Lush Trees
  const hutWallMat = new THREE.MeshStandardMaterial({ color: '#d6d3d1', roughness: 0.9 });
  const tinRoofMat = new THREE.MeshStandardMaterial({ color: '#b45309', metalness: 0.4, roughness: 0.5 });
  [
    [-280, 255], [-315, 340], [-195, 345], [-250, 390], [-115, 265],
  ].forEach(([hx, hz]) => {
    const hut = new THREE.Mesh(new THREE.BoxGeometry(10, 4.2, 8), hutWallMat);
    hut.position.set(hx, 2.1, hz);
    hut.castShadow = true;
    worldGroup.add(hut);
    const roof = new THREE.Mesh(new THREE.ConeGeometry(7.2, 2.8, 4), tinRoofMat);
    roof.position.set(hx, 5.5, hz);
    roof.rotation.y = Math.PI / 4;
    worldGroup.add(roof);
    colliders.push({ x: hx, z: hz, hw: 5.5, hd: 4.5 });
  });

  // Tropical Trees (Banyan / Palm style)
  const trunkMat = new THREE.MeshStandardMaterial({ color: '#5c4033', roughness: 0.9 });
  const leafMat = new THREE.MeshStandardMaterial({ color: '#15803d', roughness: 0.8 });
  const treeCoords = [
    [-22, -55], [22, -95], [-22, 65], [22, 130], [-170, 20], [170, -25],
    [-255, 235], [-200, 260], [-300, 275], [-125, 340], [-185, 420],
    [155, 255], [165, 195], [-80, -240], [80, -240], [-55, -340], [55, -340],
  ];
  treeCoords.forEach(([tx, tz]) => {
    const trunk = new THREE.Mesh(new THREE.CylinderGeometry(0.45, 0.7, 5.2, 7), trunkMat);
    trunk.position.set(tx, 2.6, tz);
    trunk.castShadow = true;
    worldGroup.add(trunk);
    const crown = new THREE.Mesh(new THREE.DodecahedronGeometry(3.4, 1), leafMat);
    crown.position.set(tx, 6.4, tz);
    crown.castShadow = true;
    worldGroup.add(crown);
  });

  // Street Lamps along major Dhaka avenues
  const poleMat = new THREE.MeshStandardMaterial({ color: '#334155', metalness: 0.7 });
  for (let z = -340; z <= 260; z += 75) {
    [-11.5, 11.5].forEach((lx) => {
      const pole = new THREE.Mesh(new THREE.CylinderGeometry(0.14, 0.2, 6.8, 6), poleMat);
      pole.position.set(lx, 3.4, z);
      worldGroup.add(pole);

      const bulbMat = new THREE.MeshStandardMaterial({
        color: '#fef08a',
        emissive: '#facc15',
        emissiveIntensity: 0.2,
      });
      const bulb = new THREE.Mesh(new THREE.SphereGeometry(0.32, 8, 8), bulbMat);
      bulb.position.set(lx > 0 ? lx - 1.2 : lx + 1.2, 6.6, z);
      worldGroup.add(bulb);
      streetLampLights.push(bulbMat);
    });
  }

  // Fuel Stations & Repair Shops Beacons
  const stationMeshes = [];
  SERVICE_STATIONS.forEach((st) => {
    const isFuel = st.type === 'fuel';
    const canopy = new THREE.Mesh(
      new THREE.BoxGeometry(10, 0.6, 8),
      new THREE.MeshStandardMaterial({ color: isFuel ? '#16a34a' : '#2563eb', roughness: 0.4 })
    );
    canopy.position.set(st.x, 4.4, st.z);
    worldGroup.add(canopy);

    const ring = new THREE.Mesh(
      new THREE.RingGeometry(2.6, 3.3, 28),
      new THREE.MeshBasicMaterial({
        color: isFuel ? '#22c55e' : '#38bdf8',
        side: THREE.DoubleSide,
      })
    );
    ring.rotation.x = -Math.PI / 2;
    ring.position.set(st.x, 0.08, st.z);
    worldGroup.add(ring);
    stationMeshes.push(ring);
  });

  // Active Mission Pickup & Dropoff Glowing Beacons
  const pickupBeacon = makeBeacon('#22c55e');
  const dropoffBeacon = makeBeacon('#ef4444');
  pickupBeacon.visible = false;
  dropoffBeacon.visible = false;
  worldGroup.add(pickupBeacon);
  worldGroup.add(dropoffBeacon);

  // Road Chevron Navigation Arrows (just like Image 2!)
  const navChevrons = [];
  const chevronMat = new THREE.MeshBasicMaterial({
    color: '#22c55e',
    transparent: true,
    opacity: 0.85,
    side: THREE.DoubleSide,
  });
  const chevronShape = new THREE.Shape();
  chevronShape.moveTo(0, 0.9);
  chevronShape.lineTo(0.95, -0.45);
  chevronShape.lineTo(0.55, -0.45);
  chevronShape.lineTo(0, 0.35);
  chevronShape.lineTo(-0.55, -0.45);
  chevronShape.lineTo(-0.95, -0.45);
  chevronShape.closePath();
  const chevronGeo = new THREE.ShapeGeometry(chevronShape);
  for (let i = 0; i < 8; i++) {
    const m = new THREE.Mesh(chevronGeo, chevronMat);
    m.rotation.x = -Math.PI / 2;
    m.visible = false;
    worldGroup.add(m);
    navChevrons.push(m);
  }

  // Showroom Turntable Platform for Garage & Customize (Pages 04 & 05)
  const platform = new THREE.Mesh(
    new THREE.CylinderGeometry(2.35, 2.55, 0.22, 48),
    new THREE.MeshStandardMaterial({ color: '#111827', metalness: 0.75, roughness: 0.25 })
  );
  platform.position.set(0, -0.11, 0);
  platform.receiveShadow = true;
  showroomGroup.add(platform);

  const neonRing = new THREE.Mesh(
    new THREE.RingGeometry(2.18, 2.38, 48),
    new THREE.MeshBasicMaterial({ color: '#f59e0b', side: THREE.DoubleSide })
  );
  neonRing.rotation.x = -Math.PI / 2;
  neonRing.position.set(0, 0.02, 0);
  showroomGroup.add(neonRing);

  const backdropWall = new THREE.Mesh(
    new THREE.CylinderGeometry(14, 14, 10, 32, 1, true),
    new THREE.MeshStandardMaterial({ color: '#0f172a', side: THREE.BackSide, roughness: 0.85 })
  );
  backdropWall.position.set(0, 4, 0);
  showroomGroup.add(backdropWall);

  const garageSign = new THREE.Mesh(
    new THREE.PlaneGeometry(7.2, 2.0),
    new THREE.MeshBasicMaterial({ map: createSignTexture('Delivery Garage', 'Bangladesh Edition', '#1e1b4b', '#f87171') })
  );
  garageSign.position.set(0, 3.4, -7.5);
  showroomGroup.add(garageSign);

  // Weather Rain Particle System
  const rainCount = 900;
  const rainPositions = new Float32Array(rainCount * 3);
  for (let i = 0; i < rainCount; i++) {
    rainPositions[i * 3] = (Math.random() - 0.5) * 90;
    rainPositions[i * 3 + 1] = Math.random() * 28;
    rainPositions[i * 3 + 2] = (Math.random() - 0.5) * 90;
  }
  const rainGeo = new THREE.BufferGeometry();
  rainGeo.setAttribute('position', new THREE.BufferAttribute(rainPositions, 3));
  const rainSystem = new THREE.Points(
    rainGeo,
    new THREE.PointsMaterial({ color: '#cbd5e1', size: 0.24, transparent: true, opacity: 0.65 })
  );
  rainSystem.visible = false;
  worldGroup.add(rainSystem);

  return {
    worldGroup,
    showroomGroup,
    neonRing,
    colliders,
    streetLampLights,
    pickupBeacon,
    dropoffBeacon,
    navChevrons,
    rainSystem,
    roadTexDry,
    roadTexWet,
  };
}

function makeBeacon(colorHex) {
  const g = new THREE.Group();
  const ring = new THREE.Mesh(
    new THREE.RingGeometry(2.2, 3.2, 32),
    new THREE.MeshBasicMaterial({ color: colorHex, side: THREE.DoubleSide, transparent: true, opacity: 0.9 })
  );
  ring.rotation.x = -Math.PI / 2;
  ring.position.y = 0.08;
  g.add(ring);

  const pillar = new THREE.Mesh(
    new THREE.CylinderGeometry(1.4, 2.2, 16, 20, 1, true),
    new THREE.MeshBasicMaterial({ color: colorHex, transparent: true, opacity: 0.25, side: THREE.DoubleSide })
  );
  pillar.position.y = 8;
  g.add(pillar);
  return g;
}
