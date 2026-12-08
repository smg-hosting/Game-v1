import * as THREE from 'three';

const TRAFFIC_LANES = [
  { axis: 'z', fixedX: 4.5, dir: 1, min: -420, max: 380 },
  { axis: 'z', fixedX: -4.5, dir: -1, min: -420, max: 380 },
  { axis: 'x', fixedZ: 4.5, dir: 1, min: -360, max: 360 },
  { axis: 'x', fixedZ: -4.5, dir: -1, min: -360, max: 360 },
  { axis: 'z', fixedX: -216, dir: 1, min: -240, max: 340 },
  { axis: 'z', fixedX: 224, dir: -1, min: -240, max: 310 },
];

export class TrafficManager {
  constructor(sceneGroup) {
    this.group = sceneGroup;
    this.vehicles = [];
    this.pedestrians = [];
    this.maxVehicles = 18;
    this.maxPeds = 16;
    this.spawnAll();
  }

  setDensity(quality) {
    const activeV = quality === 'LOW' ? 8 : quality === 'MEDIUM' ? 12 : quality === 'HIGH' ? 16 : 18;
    const activeP = quality === 'LOW' ? 6 : quality === 'MEDIUM' ? 10 : 16;
    this.vehicles.forEach((v, i) => { v.mesh.visible = i < activeV; });
    this.pedestrians.forEach((p, i) => { p.mesh.visible = i < activeP; });
  }

  spawnAll() {
    const types = ['cng', 'rickshaw', 'car', 'bus', 'truck', 'moto'];
    for (let i = 0; i < this.maxVehicles; i++) {
      const lane = TRAFFIC_LANES[i % TRAFFIC_LANES.length];
      const kind = types[i % types.length];
      const mesh = this.buildTrafficMesh(kind);
      const t = lane.min + ((i * 57) % (lane.max - lane.min));
      if (lane.axis === 'z') {
        mesh.position.set(lane.fixedX, 0, t);
        mesh.rotation.y = lane.dir > 0 ? 0 : Math.PI;
      } else {
        mesh.position.set(t, 0, lane.fixedZ);
        mesh.rotation.y = lane.dir > 0 ? Math.PI / 2 : -Math.PI / 2;
      }
      this.group.add(mesh);
      this.vehicles.push({
        mesh,
        lane,
        kind,
        speed: kind === 'rickshaw' ? 5.5 : kind === 'bus' || kind === 'truck' ? 9.5 : 13.0,
        radius: kind === 'bus' || kind === 'truck' ? 2.4 : 1.55,
      });
    }

    // Pedestrian AI on Dhaka & Bazaar sidewalks
    const shirtColors = ['#ef4444', '#3b82f6', '#10b981', '#f59e0b', '#e2e8f0', '#ec4899'];
    for (let i = 0; i < this.maxPeds; i++) {
      const ped = new THREE.Group();
      const shirt = new THREE.Mesh(
        new THREE.BoxGeometry(0.45, 0.72, 0.28),
        new THREE.MeshStandardMaterial({ color: shirtColors[i % shirtColors.length], roughness: 0.75 })
      );
      shirt.position.y = 1.05;
      ped.add(shirt);
      const head = new THREE.Mesh(
        new THREE.SphereGeometry(0.18, 8, 8),
        new THREE.MeshStandardMaterial({ color: '#c68642', roughness: 0.7 })
      );
      head.position.y = 1.56;
      ped.add(head);
      const legs = new THREE.Mesh(
        new THREE.BoxGeometry(0.38, 0.68, 0.24),
        new THREE.MeshStandardMaterial({ color: '#1e293b', roughness: 0.85 })
      );
      legs.position.y = 0.36;
      ped.add(legs);

      const sideX = (i % 2 === 0 ? 11.2 : -11.2);
      const zStart = -220 + i * 28;
      ped.position.set(sideX, 0, zStart);
      this.group.add(ped);
      this.pedestrians.push({
        mesh: ped,
        x: sideX,
        z: zStart,
        dir: i % 3 === 0 ? -1 : 1,
        speed: 1.6 + (i % 3) * 0.35,
      });
    }
  }

  buildTrafficMesh(kind) {
    const g = new THREE.Group();
    if (kind === 'cng') {
      // Iconic Bangladeshi Green CNG Auto-Rickshaw
      const body = new THREE.Mesh(
        new THREE.BoxGeometry(1.35, 1.15, 2.25),
        new THREE.MeshStandardMaterial({ color: '#15803d', roughness: 0.45 })
      );
      body.position.y = 0.78;
      g.add(body);
      const hood = new THREE.Mesh(
        new THREE.BoxGeometry(1.32, 0.45, 1.9),
        new THREE.MeshStandardMaterial({ color: '#1e293b', roughness: 0.85 })
      );
      hood.position.set(0, 1.48, -0.1);
      g.add(hood);
    } else if (kind === 'rickshaw') {
      // Colorful Cycle Rickshaw
      const seat = new THREE.Mesh(
        new THREE.BoxGeometry(1.15, 0.75, 1.2),
        new THREE.MeshStandardMaterial({ color: '#e11d48', roughness: 0.5 })
      );
      seat.position.set(0, 0.68, -0.35);
      g.add(seat);
      const canopy = new THREE.Mesh(
        new THREE.BoxGeometry(1.2, 0.55, 1.15),
        new THREE.MeshStandardMaterial({ color: '#facc15', roughness: 0.5 })
      );
      canopy.position.set(0, 1.38, -0.35);
      g.add(canopy);
    } else if (kind === 'bus') {
      const bus = new THREE.Mesh(
        new THREE.BoxGeometry(2.35, 2.75, 7.6),
        new THREE.MeshStandardMaterial({ color: '#0284c7', roughness: 0.5 })
      );
      bus.position.y = 1.65;
      g.add(bus);
      const stripe = new THREE.Mesh(
        new THREE.BoxGeometry(2.4, 0.45, 7.65),
        new THREE.MeshStandardMaterial({ color: '#facc15' })
      );
      stripe.position.y = 1.25;
      g.add(stripe);
    } else if (kind === 'truck') {
      const cab = new THREE.Mesh(
        new THREE.BoxGeometry(2.2, 2.2, 2.1),
        new THREE.MeshStandardMaterial({ color: '#d97706', roughness: 0.55 })
      );
      cab.position.set(0, 1.35, 2.1);
      g.add(cab);
      const bed = new THREE.Mesh(
        new THREE.BoxGeometry(2.25, 2.35, 4.8),
        new THREE.MeshStandardMaterial({ color: '#166534', roughness: 0.7 })
      );
      bed.position.set(0, 1.5, -1.4);
      g.add(bed);
    } else if (kind === 'moto') {
      const frame = new THREE.Mesh(
        new THREE.BoxGeometry(0.45, 0.65, 1.6),
        new THREE.MeshStandardMaterial({ color: '#1e293b', roughness: 0.4 })
      );
      frame.position.y = 0.65;
      g.add(frame);
    } else {
      // Sedan Car
      const colors = ['#f8fafc', '#94a3b8', '#b91c1c', '#1d4ed8'];
      const car = new THREE.Mesh(
        new THREE.BoxGeometry(1.78, 1.15, 3.9),
        new THREE.MeshStandardMaterial({ color: colors[Math.floor(Math.random() * colors.length)], roughness: 0.35 })
      );
      car.position.y = 0.75;
      g.add(car);
      const top = new THREE.Mesh(
        new THREE.BoxGeometry(1.52, 0.55, 2.0),
        new THREE.MeshStandardMaterial({ color: '#1e293b', roughness: 0.2 })
      );
      top.position.set(0, 1.52, -0.15);
      g.add(top);
    }
    return g;
  }

  update(dt, playerX, playerZ) {
    this.vehicles.forEach((v) => {
      if (!v.mesh.visible) return;
      const distSq = (v.mesh.position.x - playerX) ** 2 + (v.mesh.position.z - playerZ) ** 2;
      const slowDown = distSq < 42 ? 0.25 : 1.0;
      const step = v.speed * slowDown * dt * v.lane.dir;
      if (v.lane.axis === 'z') {
        v.mesh.position.z += step;
        if (v.lane.dir > 0 && v.mesh.position.z > v.lane.max) v.mesh.position.z = v.lane.min;
        if (v.lane.dir < 0 && v.mesh.position.z < v.lane.min) v.mesh.position.z = v.lane.max;
      } else {
        v.mesh.position.x += step;
        if (v.lane.dir > 0 && v.mesh.position.x > v.lane.max) v.mesh.position.x = v.lane.min;
        if (v.lane.dir < 0 && v.mesh.position.x < v.lane.min) v.mesh.position.x = v.lane.max;
      }
    });

    this.pedestrians.forEach((p) => {
      if (!p.mesh.visible) return;
      p.z += p.speed * p.dir * dt;
      if (p.z > 240) p.dir = -1;
      if (p.z < -240) p.dir = 1;
      p.mesh.position.set(p.x, Math.abs(Math.sin(p.z * 2.5)) * 0.08, p.z);
    });
  }
}
