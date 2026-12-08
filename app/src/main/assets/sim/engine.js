import * as THREE from 'three';
import { SoundEngine } from './audio.js';
import { VehiclePhysics } from './physics.js';
import { TrafficManager } from './traffic.js';
import { createPlayerRig, rebuildVehicleModel } from './vehicles.js';
import { createWorld, SERVICE_STATIONS, WORLD_LOCATIONS } from './world.js';

const AREA_SPAWNS = {
  'Dhaka City': { x: 0, z: 16, heading: Math.PI },
  'Local Bazaar': { x: -220, z: 12, heading: Math.PI },
  'Highway': { x: 0, z: -200, heading: Math.PI },
  'Village Area': { x: -220, z: 290, heading: Math.PI / 2 },
  'Industrial Area': { x: 220, z: -60, heading: 0 },
  'Riverside': { x: 220, z: 245, heading: 0 },
};

class DeliverySimEngine {
  constructor() {
    this.canvas = document.getElementById('viewport');
    this.renderer = new THREE.WebGLRenderer({ canvas: this.canvas, antialias: true, powerPreference: 'high-performance' });
    this.renderer.setSize(window.innerWidth, window.innerHeight);
    this.renderer.shadowMap.enabled = true;
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    this.renderer.toneMapping = THREE.ACESFilmicToneMapping;
    this.renderer.toneMappingExposure = 1.08;

    this.scene = new THREE.Scene();
    this.scene.background = new THREE.Color('#7dd3fc');
    this.scene.fog = new THREE.Fog('#93c5fd', 95, 360);

    this.camera = new THREE.PerspectiveCamera(58, window.innerWidth / window.innerHeight, 0.2, 650);
    this.camPos = new THREE.Vector3(0, 4, -8);
    this.camLook = new THREE.Vector3(0, 1.2, 6);

    // Lighting
    this.hemi = new THREE.HemisphereLight('#e0f2fe', '#334155', 0.9);
    this.scene.add(this.hemi);
    this.sun = new THREE.DirectionalLight('#fff7ed', 1.9);
    this.sun.position.set(45, 72, 35);
    this.sun.castShadow = true;
    this.sun.shadow.mapSize.set(1024, 1024);
    this.sun.shadow.camera.near = 5;
    this.sun.shadow.camera.far = 220;
    const d = 55;
    this.sun.shadow.camera.left = -d;
    this.sun.shadow.camera.right = d;
    this.sun.shadow.camera.top = d;
    this.sun.shadow.camera.bottom = -d;
    this.scene.add(this.sun);
    this.scene.add(this.sun.target);

    // World & Actors
    this.world = createWorld(this.scene);
    this.traffic = new TrafficManager(this.world.worldGroup);
    this.physics = new VehiclePhysics();
    this.sound = new SoundEngine();

    this.vehicleConfig = {
      vehicleId: 'xtreme_160r',
      paintColor: '#e11d48',
      wheelColor: '#e2e8f0',
      decalColor: '#fbbf24',
      outfitColor: '#dc2626',
      helmetColor: '#ef4444',
      boxColor: '#ea580c',
      boxStyle: 'standard',
      accessory: 'none',
      packageAttached: false,
    };
    this.playerRig = createPlayerRig(this.vehicleConfig);
    this.scene.add(this.playerRig.root);

    // Mode & State
    this.mode = 'LOBBY'; // LOBBY | GARAGE | CUSTOMIZE | GAMEPLAY
    this.weather = 'CLEAR'; // CLEAR | SUNSET | RAIN | NIGHT
    this.quality = 'HIGH'; // LOW | MEDIUM | HIGH | ULTRA
    this.renderScale = 1.0;
    this.cameraMode = 'CHASE'; // CHASE | CLOSE | HOOD | CINEMATIC
    this.headlightOn = true;
    this.paused = false;
    this.turntableYaw = 0.65;
    this.turntablePitch = 0.25;
    this.controlSensitivity = 1.0;
    this.cameraSensitivity = 1.0;
    this.speedBoostActive = false;

    this.activeTarget = null; // { x, z, phase: 'PICKUP' | 'DROPOFF', label }
    this.missionStage = 'NONE'; // NONE | TO_PICKUP | TO_DROPOFF

    this.input = { throttle: false, brake: false, left: false, right: false, handbrake: false };
    this.lastTime = performance.now();
    this.telemetryAccum = 0;

    this.bindInputs();
    this.setMode('LOBBY');
    this.setWeather('SUNSET');
    this.animate();
  }

  bindInputs() {
    window.addEventListener('resize', () => {
      this.camera.aspect = window.innerWidth / window.innerHeight;
      this.camera.updateProjectionMatrix();
      this.renderer.setSize(window.innerWidth, window.innerHeight);
    });

    // Touch / Mouse 360 Turntable Drag
    let dragging = false;
    let lastX = 0;
    let lastY = 0;
    const onDown = (x, y) => {
      this.sound.ensureStarted();
      if (this.mode === 'GARAGE' || this.mode === 'CUSTOMIZE') {
        dragging = true;
        lastX = x;
        lastY = y;
      }
    };
    const onMove = (x, y) => {
      if (!dragging) return;
      const dx = x - lastX;
      const dy = y - lastY;
      lastX = x;
      lastY = y;
      this.turntableYaw -= dx * 0.011 * this.cameraSensitivity;
      this.turntablePitch = Math.max(0.08, Math.min(0.65, this.turntablePitch + dy * 0.005));
    };
    const onUp = () => { dragging = false; };

    this.canvas.addEventListener('pointerdown', (e) => onDown(e.clientX, e.clientY));
    window.addEventListener('pointermove', (e) => onMove(e.clientX, e.clientY));
    window.addEventListener('pointerup', onUp);

    // PC Keyboard Controls
    const keyMap = {
      KeyW: 'throttle', ArrowUp: 'throttle',
      KeyS: 'brake', ArrowDown: 'brake',
      KeyA: 'left', ArrowLeft: 'left',
      KeyD: 'right', ArrowRight: 'right',
      Space: 'handbrake',
    };
    window.addEventListener('keydown', (e) => {
      this.sound.ensureStarted();
      if (keyMap[e.code]) {
        this.input[keyMap[e.code]] = true;
      } else if (e.code === 'KeyC') {
        this.cycleCamera();
      } else if (e.code === 'KeyE') {
        this.triggerInteract();
      } else if (e.code === 'KeyH') {
        this.sound.playHorn();
      }
    });
    window.addEventListener('keyup', (e) => {
      if (keyMap[e.code]) this.input[keyMap[e.code]] = false;
    });
  }

  setMode(mode) {
    this.mode = mode;
    const isShowroom = mode === 'GARAGE' || mode === 'CUSTOMIZE';
    this.world.worldGroup.visible = !isShowroom;
    this.world.showroomGroup.visible = isShowroom;
    if (isShowroom) {
      this.playerRig.root.position.set(0, 0, 0);
      this.playerRig.root.rotation.set(0, 0, 0);
      this.playerRig.leanGroup.rotation.set(0, 0, 0);
      this.scene.background = new THREE.Color('#090f24');
      this.scene.fog = new THREE.Fog('#090f24', 18, 42);
      if (this.playerRig.headlightSpot) this.playerRig.headlightSpot.intensity = 1.5;
    } else if (mode === 'LOBBY') {
      this.playerRig.root.position.set(14, 0, -14);
      this.playerRig.root.rotation.set(0, -0.65, 0);
      this.playerRig.leanGroup.rotation.set(0, 0, 0);
      this.applyWeatherColors();
    } else {
      this.applyWeatherColors();
    }
  }

  setWeather(weather) {
    this.weather = weather || 'CLEAR';
    if (this.mode !== 'GARAGE' && this.mode !== 'CUSTOMIZE') {
      this.applyWeatherColors();
    }
  }

  applyWeatherColors() {
    const isRain = this.weather === 'RAIN';
    const isNight = this.weather === 'NIGHT';
    const isSunset = this.weather === 'SUNSET';

    if (isNight) {
      this.scene.background = new THREE.Color('#060b19');
      this.scene.fog = new THREE.Fog('#0b132b', 45, 210);
      this.hemi.intensity = 0.35;
      this.sun.intensity = 0.45;
      this.sun.color.set('#93c5fd');
    } else if (isRain) {
      this.scene.background = new THREE.Color('#475569');
      this.scene.fog = new THREE.Fog('#64748b', 35, 190);
      this.hemi.intensity = 0.65;
      this.sun.intensity = 0.85;
      this.sun.color.set('#cbd5e1');
    } else if (isSunset) {
      this.scene.background = new THREE.Color('#fb923c');
      this.scene.fog = new THREE.Fog('#f97316', 90, 340);
      this.hemi.intensity = 0.85;
      this.sun.intensity = 1.65;
      this.sun.color.set('#fed7aa');
    } else {
      this.scene.background = new THREE.Color('#60a5fa');
      this.scene.fog = new THREE.Fog('#93c5fd', 95, 360);
      this.hemi.intensity = 0.95;
      this.sun.intensity = 1.9;
      this.sun.color.set('#fff7ed');
    }

    this.world.rainSystem.visible = isRain;
    this.world.streetLampLights.forEach((m) => {
      m.emissiveIntensity = (isNight || isRain) ? 2.4 : 0.25;
    });

    // Wet road reflections when raining
    this.world.worldGroup.children.forEach((child) => {
      if (child.userData && child.userData.isRoad) {
        child.material.roughness = isRain ? 0.18 : 0.78;
        child.material.metalness = isRain ? 0.48 : 0.08;
      }
    });
  }

  setGraphics(quality, renderScale = 1.0, shadowEnabled = true) {
    this.quality = quality || 'HIGH';
    this.renderScale = Math.max(0.5, Math.min(1.5, renderScale));
    const dpr = Math.min(window.devicePixelRatio || 1, quality === 'LOW' ? 0.85 : quality === 'MEDIUM' ? 1.1 : quality === 'HIGH' ? 1.4 : 2.0);
    this.renderer.setPixelRatio(dpr * this.renderScale);
    this.renderer.shadowMap.enabled = shadowEnabled && quality !== 'LOW';
    this.traffic.setDensity(this.quality);
  }

  applyConfig(cfg) {
    Object.assign(this.vehicleConfig, cfg);
    rebuildVehicleModel(this.playerRig, this.vehicleConfig);
    if (cfg.stats) this.physics.setStats(cfg.stats);
    if (cfg.soundVolume !== undefined || cfg.musicVolume !== undefined) {
      this.sound.setVolumes(cfg.soundVolume ?? 0.75, cfg.musicVolume ?? 0.5);
    }
    if (cfg.controlSensitivity !== undefined) this.controlSensitivity = cfg.controlSensitivity;
    if (cfg.cameraSensitivity !== undefined) this.cameraSensitivity = cfg.cameraSensitivity;
    if (cfg.cameraMode) this.cameraMode = cfg.cameraMode;
    if (cfg.speedBoostActive !== undefined) this.speedBoostActive = Boolean(cfg.speedBoostActive);
  }

  startRide(spawnArea, jobPayload) {
    const spawn = AREA_SPAWNS[spawnArea] || AREA_SPAWNS['Dhaka City'];
    this.physics.reset(spawn.x, spawn.z, spawn.heading);
    this.paused = false;
    this.setMode('GAMEPLAY');

    if (jobPayload && jobPayload.pickupId && jobPayload.dropId) {
      const pLoc = WORLD_LOCATIONS.find((l) => l.id === jobPayload.pickupId) || WORLD_LOCATIONS[1];
      const dLoc = WORLD_LOCATIONS.find((l) => l.id === jobPayload.dropId) || WORLD_LOCATIONS[2];
      this.jobLocations = { pickup: pLoc, dropoff: dLoc };
      if (jobPayload.stage === 'TO_DROPOFF') {
        this.missionStage = 'TO_DROPOFF';
        this.activeTarget = dLoc;
        this.vehicleConfig.packageAttached = true;
      } else {
        this.missionStage = 'TO_PICKUP';
        this.activeTarget = pLoc;
        this.vehicleConfig.packageAttached = false;
      }
      rebuildVehicleModel(this.playerRig, this.vehicleConfig);
    } else {
      this.jobLocations = null;
      this.missionStage = 'NONE';
      this.activeTarget = null;
      this.vehicleConfig.packageAttached = false;
      rebuildVehicleModel(this.playerRig, this.vehicleConfig);
    }
    this.updateBeacons();
  }

  updateBeacons() {
    this.world.pickupBeacon.visible = this.missionStage === 'TO_PICKUP' && !!this.jobLocations;
    this.world.dropoffBeacon.visible = this.missionStage === 'TO_DROPOFF' && !!this.jobLocations;
    if (this.jobLocations) {
      this.world.pickupBeacon.position.set(this.jobLocations.pickup.x, 0, this.jobLocations.pickup.z);
      this.world.dropoffBeacon.position.set(this.jobLocations.dropoff.x, 0, this.jobLocations.dropoff.z);
    }
  }

  setControl(key, down) {
    this.sound.ensureStarted();
    if (key in this.input) {
      this.input[key] = Boolean(down);
    }
  }

  cycleCamera() {
    const order = ['CHASE', 'CLOSE', 'HOOD', 'CINEMATIC'];
    const idx = (order.indexOf(this.cameraMode) + 1) % order.length;
    this.cameraMode = order[idx];
    this.emitWorldEvent({ type: 'CAMERA_CHANGED', cameraMode: this.cameraMode });
  }

  toggleHeadlight() {
    this.headlightOn = !this.headlightOn;
    if (this.playerRig.headlightSpot) {
      this.playerRig.headlightSpot.intensity = this.headlightOn ? 4.0 : 0.0;
    }
  }

  refuelFull() {
    this.physics.fuel = 100;
  }

  repairFull() {
    this.physics.health = 100;
  }

  triggerInteract() {
    if (this.mode !== 'GAMEPLAY') return;
    if (this.missionStage === 'TO_PICKUP' && this.jobLocations) {
      const dist = Math.hypot(this.physics.x - this.jobLocations.pickup.x, this.physics.z - this.jobLocations.pickup.z);
      if (dist < 14) {
        this.missionStage = 'TO_DROPOFF';
        this.activeTarget = this.jobLocations.dropoff;
        this.vehicleConfig.packageAttached = true;
        rebuildVehicleModel(this.playerRig, this.vehicleConfig);
        this.updateBeacons();
        this.emitWorldEvent({ type: 'PACKAGE_PICKED_UP' });
        return;
      }
    } else if (this.missionStage === 'TO_DROPOFF' && this.jobLocations) {
      const dist = Math.hypot(this.physics.x - this.jobLocations.dropoff.x, this.physics.z - this.jobLocations.dropoff.z);
      if (dist < 14) {
        this.missionStage = 'NONE';
        this.activeTarget = null;
        this.vehicleConfig.packageAttached = false;
        rebuildVehicleModel(this.playerRig, this.vehicleConfig);
        this.updateBeacons();
        this.emitWorldEvent({
          type: 'DELIVERY_COMPLETED',
          distanceMeters: Math.round(this.physics.distanceMeters),
          health: Math.round(this.physics.health),
        });
        return;
      }
    }

    // Check Fuel or Repair stations
    const nearest = this.findNearestStation();
    if (nearest && nearest.dist < 12) {
      this.emitWorldEvent({ type: nearest.station.type === 'fuel' ? 'FUEL_STATION_INTERACT' : 'REPAIR_STATION_INTERACT', name: nearest.station.name });
    }
  }

  findNearestStation() {
    let best = null;
    for (const st of SERVICE_STATIONS) {
      const dist = Math.hypot(this.physics.x - st.x, this.physics.z - st.z);
      if (!best || dist < best.dist) best = { station: st, dist };
    }
    return best;
  }

  updateNavigationChevrons(timeSec) {
    const chevrons = this.world.navChevrons;
    if (this.mode !== 'GAMEPLAY' || !this.activeTarget) {
      chevrons.forEach((c) => { c.visible = false; });
      return;
    }
    const dx = this.activeTarget.x - this.physics.x;
    const dz = this.activeTarget.z - this.physics.z;
    const dist = Math.hypot(dx, dz);
    const angle = Math.atan2(dx, dz);

    chevrons.forEach((c, idx) => {
      const d = 5 + idx * 4.5 + ((timeSec * 6) % 4.5);
      if (d < dist - 2) {
        c.visible = true;
        c.position.set(this.physics.x + Math.sin(angle) * d, 0.14, this.physics.z + Math.cos(angle) * d);
        c.rotation.z = -angle;
      } else {
        c.visible = false;
      }
    });
  }

  emitTelemetry(kmh, onRoad) {
    if (!window.AndroidBridge || !window.AndroidBridge.onTelemetry) return;
    let targetDist = -1;
    let targetX = 0;
    let targetZ = 0;
    if (this.activeTarget) {
      targetDist = Math.round(Math.hypot(this.activeTarget.x - this.physics.x, this.activeTarget.z - this.physics.z));
      targetX = Math.round(this.activeTarget.x);
      targetZ = Math.round(this.activeTarget.z);
    }
    const st = this.findNearestStation();
    const nearAction = this.missionStage === 'TO_PICKUP' && targetDist >= 0 && targetDist < 14
      ? 'PICKUP'
      : this.missionStage === 'TO_DROPOFF' && targetDist >= 0 && targetDist < 14
        ? 'DELIVER'
        : (st && st.dist < 12)
          ? (st.station.type === 'fuel' ? 'REFUEL' : 'REPAIR')
          : 'NONE';

    const payload = {
      kmh,
      fuel: Math.round(this.physics.fuel),
      health: Math.round(this.physics.health),
      x: Math.round(this.physics.x * 10) / 10,
      z: Math.round(this.physics.z * 10) / 10,
      heading: Math.round(this.physics.heading * 100) / 100,
      distanceMeters: Math.round(this.physics.distanceMeters),
      targetDist,
      targetX,
      targetZ,
      stage: this.missionStage,
      nearAction,
      onRoad,
    };
    window.AndroidBridge.onTelemetry(JSON.stringify(payload));
  }

  emitWorldEvent(obj) {
    if (window.AndroidBridge && window.AndroidBridge.onWorldEvent) {
      window.AndroidBridge.onWorldEvent(JSON.stringify(obj));
    }
  }

  animate() {
    requestAnimationFrame(() => this.animate());
    const now = performance.now();
    const dt = Math.min(0.05, (now - this.lastTime) / 1000);
    this.lastTime = now;
    const tSec = now * 0.001;

    if (this.mode === 'GARAGE' || this.mode === 'CUSTOMIZE') {
      this.turntableYaw += dt * 0.22;
      const dist = this.playerRig.type === 'van' || this.playerRig.type === 'truck' || this.playerRig.type === 'pickup' ? 5.6 : 3.55;
      const camX = Math.sin(this.turntableYaw) * dist;
      const camZ = Math.cos(this.turntableYaw) * dist;
      const camY = 1.05 + this.turntablePitch * 2.2;
      this.camera.position.lerp(new THREE.Vector3(camX, camY, camZ), 0.16);
      this.camera.lookAt(0, 0.85, 0);
      this.sound.updateEngine(0, false, false);
    } else if (this.mode === 'LOBBY') {
      const orbit = Math.sin(tSec * 0.28) * 0.35;
      this.camera.position.set(17.5 + orbit, 2.2, -10.5);
      this.camera.lookAt(13.2, 1.0, -14.5);
      this.traffic.update(dt, 0, 0);
      this.sound.updateEngine(0, false, false);
    } else if (this.mode === 'GAMEPLAY') {
      if (!this.paused) {
        const res = this.physics.step(
          dt,
          this.input,
          {
            weather: this.weather,
            speedBoostActive: this.speedBoostActive,
            sensitivity: this.controlSensitivity,
            isTwoWheeler: this.playerRig.type === 'bike' || this.playerRig.type === 'scooter' || this.playerRig.type === 'sport',
          },
          this.world.colliders,
          this.traffic.vehicles
        );

        if (res.hitIntensity > 0.1) {
          this.sound.playCollision(res.hitIntensity);
          this.emitWorldEvent({ type: 'COLLISION', intensity: res.hitIntensity, health: Math.round(this.physics.health) });
        }

        // Update vehicle transform & wheels
        this.playerRig.root.position.set(this.physics.x, 0, this.physics.z);
        this.playerRig.root.rotation.y = this.physics.heading;
        this.playerRig.leanGroup.rotation.z = this.physics.lean;
        this.playerRig.wheels.forEach((w) => { w.rotation.x = this.physics.wheelAngle; });
        if (this.playerRig.tailLightMat) {
          this.playerRig.tailLightMat.emissiveIntensity = this.input.brake ? 3.2 : 1.0;
        }

        // Move shadow camera with player
        this.sun.position.set(this.physics.x + 42, 70, this.physics.z + 32);
        this.sun.target.position.set(this.physics.x, 0, this.physics.z);

        // Rain follows player
        if (this.world.rainSystem.visible) {
          this.world.rainSystem.position.set(this.physics.x, 0, this.physics.z);
          const posArr = this.world.rainSystem.geometry.attributes.position.array;
          for (let i = 1; i < posArr.length; i += 3) {
            posArr[i] -= 28 * dt;
            if (posArr[i] < 0) posArr[i] = 28;
          }
          this.world.rainSystem.geometry.attributes.position.needsUpdate = true;
        }

        this.traffic.update(dt, this.physics.x, this.physics.z);
        this.updateNavigationChevrons(tSec);

        // Camera Modes
        const h = this.physics.heading;
        let desiredPos;
        let desiredLook;
        if (this.cameraMode === 'HOOD') {
          desiredPos = new THREE.Vector3(this.physics.x + Math.sin(h) * 0.4, 1.55, this.physics.z + Math.cos(h) * 0.4);
          desiredLook = new THREE.Vector3(this.physics.x + Math.sin(h) * 18, 1.2, this.physics.z + Math.cos(h) * 18);
        } else if (this.cameraMode === 'CLOSE') {
          desiredPos = new THREE.Vector3(this.physics.x - Math.sin(h) * 3.8, 2.15, this.physics.z - Math.cos(h) * 3.8);
          desiredLook = new THREE.Vector3(this.physics.x + Math.sin(h) * 8, 1.15, this.physics.z + Math.cos(h) * 8);
        } else if (this.cameraMode === 'CINEMATIC') {
          desiredPos = new THREE.Vector3(this.physics.x - Math.sin(h + 0.55) * 7.2, 3.6, this.physics.z - Math.cos(h + 0.55) * 7.2);
          desiredLook = new THREE.Vector3(this.physics.x + Math.sin(h) * 4, 1.0, this.physics.z + Math.cos(h) * 4);
        } else {
          // Standard CHASE matching Image 2
          desiredPos = new THREE.Vector3(this.physics.x - Math.sin(h) * 5.6, 2.75, this.physics.z - Math.cos(h) * 5.6);
          desiredLook = new THREE.Vector3(this.physics.x + Math.sin(h) * 9, 1.25, this.physics.z + Math.cos(h) * 9);
        }
        this.camPos.lerp(desiredPos, 1 - Math.exp(-8 * dt));
        this.camLook.lerp(desiredLook, 1 - Math.exp(-10 * dt));
        this.camera.position.copy(this.camPos);
        this.camera.lookAt(this.camLook);

        const speedRatio = Math.min(1, res.kmh / 120);
        this.sound.updateEngine(speedRatio, true, this.weather === 'RAIN');

        this.telemetryAccum += dt;
        if (this.telemetryAccum >= 0.07) {
          this.telemetryAccum = 0;
          this.emitTelemetry(res.kmh, res.onRoad);
        }
      } else {
        this.sound.updateEngine(0, false, false);
      }
    }

    this.renderer.render(this.scene, this.camera);
  }
}

const sim = new DeliverySimEngine();
window.DeliverySim = {
  setMode: (m) => sim.setMode(m),
  setWeather: (w) => sim.setWeather(w),
  setGraphics: (q, s, sh) => sim.setGraphics(q, s, sh),
  applyConfig: (jsonStr) => sim.applyConfig(JSON.parse(jsonStr)),
  startRide: (area, jobJson) => sim.startRide(area, jobJson ? JSON.parse(jobJson) : null),
  setControl: (k, d) => sim.setControl(k, d),
  cycleCamera: () => sim.cycleCamera(),
  toggleHeadlight: () => sim.toggleHeadlight(),
  playHorn: () => sim.sound.playHorn(),
  interact: () => sim.triggerInteract(),
  refuelFull: () => sim.refuelFull(),
  repairFull: () => sim.repairFull(),
  setPaused: (p) => { sim.paused = Boolean(p); },
};
