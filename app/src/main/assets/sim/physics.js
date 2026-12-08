import { ROAD_LINES } from './world.js';

export class VehiclePhysics {
  constructor() {
    this.reset(0, 12, 0);
  }

  reset(x = 0, z = 12, heading = 0) {
    this.x = x;
    this.z = z;
    this.heading = heading; // radians, 0 = +Z forward
    this.speed = 0; // m/s
    this.lean = 0;
    this.wheelAngle = 0;
    this.distanceMeters = 0;
    this.fuel = 100;
    this.health = 100;
    this.collisionCooldown = 0;
    this.stats = {
      topSpeedKmh: 115,
      accelPower: 18,
      handling: 2.4,
      brakePower: 28,
    };
  }

  setStats(stats) {
    this.stats = {
      topSpeedKmh: stats.topSpeedKmh || 115,
      accelPower: stats.accelPower || 18,
      handling: stats.handling || 2.4,
      brakePower: stats.brakePower || 28,
    };
  }

  isOnRoad(x, z) {
    for (let i = 0; i < ROAD_LINES.length; i++) {
      const r = ROAD_LINES[i];
      const halfW = r.width * 0.55;
      if (r.x1 === r.x2) {
        if (Math.abs(x - r.x1) <= halfW && z >= Math.min(r.z1, r.z2) - 10 && z <= Math.max(r.z1, r.z2) + 10) {
          return true;
        }
      } else {
        if (Math.abs(z - r.z1) <= halfW && x >= Math.min(r.x1, r.x2) - 10 && x <= Math.max(r.x1, r.x2) + 10) {
          return true;
        }
      }
    }
    return false;
  }

  step(dt, input, options, colliders, trafficVehicles) {
    if (this.collisionCooldown > 0) this.collisionCooldown -= dt;

    const { weather, speedBoostActive, sensitivity = 1.0, isTwoWheeler = true } = options;
    const isWet = weather === 'RAIN';
    const onRoad = this.isOnRoad(this.x, this.z);

    // Condition & fuel degrade performance realistically
    const damageFactor = this.health < 35 ? 0.62 : this.health < 65 ? 0.85 : 1.0;
    const boostFactor = speedBoostActive ? 1.28 : 1.0;
    const surfaceFactor = onRoad ? 1.0 : 0.72;
    const maxSpeedMs = (this.stats.topSpeedKmh / 3.6) * damageFactor * boostFactor * surfaceFactor;

    const hasFuel = this.fuel > 0.1;

    if (input.throttle && hasFuel) {
      const accel = this.stats.accelPower * (isWet ? 0.88 : 1.0) * boostFactor * damageFactor;
      this.speed += accel * dt;
    } else if (input.brake) {
      if (this.speed > 0.8) {
        this.speed -= this.stats.brakePower * (isWet ? 0.76 : 1.0) * dt;
      } else {
        // Reverse
        this.speed -= 9.5 * dt;
      }
    } else {
      // Rolling resistance
      const drag = onRoad ? 4.2 : 8.5;
      if (Math.abs(this.speed) < 0.25) {
        this.speed = 0;
      } else {
        this.speed -= Math.sign(this.speed) * drag * dt;
      }
    }

    if (input.handbrake) {
      this.speed *= Math.max(0, 1 - 4.8 * dt);
    }

    this.speed = Math.max(-7.5, Math.min(maxSpeedMs, this.speed));

    // Steering & lean
    const steerInput = (input.left ? 1 : 0) - (input.right ? 1 : 0);
    const speedNorm = Math.min(1, Math.abs(this.speed) / 9);
    const wetGrip = isWet ? 0.82 : 1.0;
    const steerRate = this.stats.handling * sensitivity * wetGrip * speedNorm * (this.speed >= -0.1 ? 1 : -1);
    this.heading += steerInput * steerRate * dt;

    const targetLean = isTwoWheeler ? -steerInput * 0.34 * speedNorm : -steerInput * 0.05 * speedNorm;
    this.lean += (targetLean - this.lean) * Math.min(1, 9 * dt);

    const prevX = this.x;
    const prevZ = this.z;
    this.x += Math.sin(this.heading) * this.speed * dt;
    this.z += Math.cos(this.heading) * this.speed * dt;

    // World bounds clamp (-470..470)
    this.x = Math.max(-460, Math.min(460, this.x));
    this.z = Math.max(-460, Math.min(440, this.z));

    const moved = Math.hypot(this.x - prevX, this.z - prevZ);
    this.distanceMeters += moved;
    this.wheelAngle += (this.speed * dt) / 0.34;

    // Fuel consumption proportional to engine load
    if (Math.abs(this.speed) > 0.5 || input.throttle) {
      const burnRate = (0.045 + (Math.abs(this.speed) / 30) * 0.085) * dt;
      this.fuel = Math.max(0, this.fuel - burnRate);
    }

    // Building AABB Collisions
    let hitIntensity = 0;
    const bikeRadius = 1.05;
    for (let i = 0; i < colliders.length; i++) {
      const c = colliders[i];
      const closestX = Math.max(c.x - c.hw, Math.min(this.x, c.x + c.hw));
      const closestZ = Math.max(c.z - c.hd, Math.min(this.z, c.z + c.hd));
      const dx = this.x - closestX;
      const dz = this.z - closestZ;
      const distSq = dx * dx + dz * dz;
      if (distSq < bikeRadius * bikeRadius) {
        const dist = Math.sqrt(distSq) || 0.01;
        const push = bikeRadius - dist + 0.08;
        this.x += (dx / dist) * push;
        this.z += (dz / dist) * push;
        if (Math.abs(this.speed) > 4.5 && this.collisionCooldown <= 0) {
          hitIntensity = Math.min(1, Math.abs(this.speed) / 26);
          this.health = Math.max(5, this.health - Math.round(4 + hitIntensity * 14));
          this.collisionCooldown = 0.7;
        }
        this.speed *= -0.25;
      }
    }

    // Traffic Vehicle Collisions
    for (let i = 0; i < trafficVehicles.length; i++) {
      const tv = trafficVehicles[i];
      if (!tv.mesh.visible) continue;
      const dx = this.x - tv.mesh.position.x;
      const dz = this.z - tv.mesh.position.z;
      const minD = bikeRadius + tv.radius;
      const dSq = dx * dx + dz * dz;
      if (dSq < minD * minD) {
        const d = Math.sqrt(dSq) || 0.01;
        const push = minD - d + 0.1;
        this.x += (dx / d) * push;
        this.z += (dz / d) * push;
        if (Math.abs(this.speed) > 3.5 && this.collisionCooldown <= 0) {
          hitIntensity = Math.min(1, Math.abs(this.speed) / 22);
          this.health = Math.max(5, this.health - Math.round(5 + hitIntensity * 16));
          this.collisionCooldown = 0.8;
        }
        this.speed *= -0.35;
      }
    }

    return {
      kmh: Math.round(Math.abs(this.speed) * 3.6),
      onRoad,
      hitIntensity,
    };
  }
}
