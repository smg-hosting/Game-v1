export class SoundEngine {
  constructor() {
    this.ctx = null;
    this.engineOsc = null;
    this.engineGain = null;
    this.rainNode = null;
    this.rainGain = null;
    this.sfxVolume = 0.75;
    this.musicVolume = 0.5;
    this.started = false;
  }

  ensureStarted() {
    if (this.started) return;
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    try {
      this.ctx = new AudioCtx();
      // Engine rumble synth
      this.engineOsc = this.ctx.createOscillator();
      this.engineOsc.type = 'sawtooth';
      this.engineOsc.frequency.value = 55;

      const filter = this.ctx.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.value = 260;

      this.engineGain = this.ctx.createGain();
      this.engineGain.gain.value = 0.0;

      this.engineOsc.connect(filter);
      filter.connect(this.engineGain);
      this.engineGain.connect(this.ctx.destination);
      this.engineOsc.start();
      this.engineFilter = filter;

      // Rain white noise buffer
      const bufferSize = this.ctx.sampleRate * 2;
      const buffer = this.ctx.createBuffer(1, bufferSize, this.ctx.sampleRate);
      const data = buffer.getChannelData(0);
      for (let i = 0; i < bufferSize; i++) {
        data[i] = Math.random() * 2 - 1;
      }
      this.rainNode = this.ctx.createBufferSource();
      this.rainNode.buffer = buffer;
      this.rainNode.loop = true;

      const rainFilter = this.ctx.createBiquadFilter();
      rainFilter.type = 'bandpass';
      rainFilter.frequency.value = 1100;

      this.rainGain = this.ctx.createGain();
      this.rainGain.gain.value = 0;

      this.rainNode.connect(rainFilter);
      rainFilter.connect(this.rainGain);
      this.rainGain.connect(this.ctx.destination);
      this.rainNode.start();
      this.started = true;
    } catch (_) {
      // Ignore if AudioContext blocked before gesture
    }
  }

  setVolumes(sfx, music) {
    this.sfxVolume = Math.max(0, Math.min(1, sfx));
    this.musicVolume = Math.max(0, Math.min(1, music));
  }

  updateEngine(speedRatio, active, isRaining) {
    if (!this.started || !this.ctx) return;
    if (this.ctx.state === 'suspended' && active) {
      this.ctx.resume().catch(() => {});
    }
    const now = this.ctx.currentTime;
    const targetVol = active ? (0.04 + speedRatio * 0.09) * this.sfxVolume : 0;
    const targetFreq = 46 + speedRatio * 145;
    this.engineGain.gain.setTargetAtTime(targetVol, now, 0.08);
    this.engineOsc.frequency.setTargetAtTime(targetFreq, now, 0.06);
    if (this.engineFilter) {
      this.engineFilter.frequency.setTargetAtTime(220 + speedRatio * 680, now, 0.08);
    }
    if (this.rainGain) {
      const rVol = active && isRaining ? 0.04 * this.sfxVolume : 0;
      this.rainGain.gain.setTargetAtTime(rVol, now, 0.25);
    }
  }

  playHorn() {
    this.ensureStarted();
    if (!this.ctx || this.sfxVolume <= 0.01) return;
    const now = this.ctx.currentTime;
    [420, 525].forEach((freq) => {
      const osc = this.ctx.createOscillator();
      const gain = this.ctx.createGain();
      osc.type = 'square';
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(0.08 * this.sfxVolume, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.26);
      osc.connect(gain);
      gain.connect(this.ctx.destination);
      osc.start(now);
      osc.stop(now + 0.28);
    });
  }

  playCollision(intensity = 0.6) {
    this.ensureStarted();
    if (!this.ctx || this.sfxVolume <= 0.01) return;
    const now = this.ctx.currentTime;
    const osc = this.ctx.createOscillator();
    const gain = this.ctx.createGain();
    osc.type = 'triangle';
    osc.frequency.setValueAtTime(140, now);
    osc.frequency.exponentialRampToValueAtTime(35, now + 0.22);
    gain.gain.setValueAtTime(0.18 * intensity * this.sfxVolume, now);
    gain.gain.exponentialRampToValueAtTime(0.001, now + 0.24);
    osc.connect(gain);
    gain.connect(this.ctx.destination);
    osc.start(now);
    osc.stop(now + 0.25);
  }

  playBrake() {
    if (!this.ctx || this.sfxVolume <= 0.01) return;
    const now = this.ctx.currentTime;
    const osc = this.ctx.createOscillator();
    const gain = this.ctx.createGain();
    osc.type = 'sine';
    osc.frequency.setValueAtTime(920, now);
    osc.frequency.exponentialRampToValueAtTime(620, now + 0.14);
    gain.gain.setValueAtTime(0.025 * this.sfxVolume, now);
    gain.gain.exponentialRampToValueAtTime(0.001, now + 0.15);
    osc.connect(gain);
    gain.connect(this.ctx.destination);
    osc.start(now);
    osc.stop(now + 0.16);
  }
}
