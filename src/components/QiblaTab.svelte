<script>
  import { Compass } from 'lucide-svelte';
  import { getQiblaAngle } from '../lib/prayer.js';

  let { cityName, latitude, longitude } = $props();

  let qiblaAngle = $derived(getQiblaAngle(latitude, longitude));
  let targetHeading = 0;
  let heading = $state(0);
  let sensorActive = $state(false);
  let needsIosPermission = $state(
    typeof DeviceOrientationEvent !== 'undefined' &&
      typeof DeviceOrientationEvent.requestPermission === 'function'
  );

  const ticks = Array.from({ length: 24 }, (_, idx) => idx * 15);

  function handleOrientation(e) {
    let compassHeading = null;
    if (typeof e.webkitCompassHeading === 'number') {
      compassHeading = e.webkitCompassHeading;
    } else if (typeof e.alpha === 'number') {
      compassHeading = (360 - e.alpha) % 360;
    }
    if (compassHeading !== null && !Number.isNaN(compassHeading)) {
      sensorActive = true;
      targetHeading = compassHeading;
    }
  }

  async function enableIosCompass() {
    try {
      const res = await DeviceOrientationEvent.requestPermission();
      if (res === 'granted') {
        needsIosPermission = false;
        window.addEventListener('deviceorientation', handleOrientation, true);
      }
    } catch (_) {}
  }

  $effect(() => {
    const useNativeCompass =
      typeof window !== 'undefined' &&
      window.AdzanNative &&
      typeof window.AdzanNative.startCompass === 'function' &&
      window.AdzanNative.startCompass();

    if (!useNativeCompass && !needsIosPermission) {
      window.addEventListener('deviceorientationabsolute', handleOrientation, true);
      window.addEventListener('deviceorientation', handleOrientation, true);
    }

    let rafId;
    const animate = () => {
      if (useNativeCompass) {
        const nativeHeading = window.AdzanNative.getCompassHeading();
        if (nativeHeading >= 0) {
          sensorActive = true;
          targetHeading = nativeHeading;
        }
      }
      if (sensorActive) {
        const diff = ((targetHeading - heading + 540) % 360) - 180;
        if (Math.abs(diff) > 0.05) {
          heading = (heading + diff * 0.16 + 360) % 360;
        }
      }
      rafId = requestAnimationFrame(animate);
    };
    rafId = requestAnimationFrame(animate);

    return () => {
      cancelAnimationFrame(rafId);
      if (useNativeCompass) {
        window.AdzanNative.stopCompass();
      } else {
        window.removeEventListener('deviceorientationabsolute', handleOrientation, true);
        window.removeEventListener('deviceorientation', handleOrientation, true);
      }
    };
  });

  let needleRotation = $derived((qiblaAngle - heading + 360) % 360);
  let delta = $derived(Math.abs(((needleRotation + 180) % 360) - 180));
  let isAligned = $derived(sensorActive && delta <= 4);
</script>

<div class="qibla-page">
  <div class="header">
    <h2>Kompas Arah Kiblat</h2>
    <p>{cityName} • {latitude.toFixed(2)}°, {longitude.toFixed(2)}°</p>
  </div>

  <div class="compass-card">
    <div class="compass-wrap">
      <svg viewBox="0 0 260 260" class="compass-svg">
        <circle
          cx="130"
          cy="130"
          r="116"
          fill="none"
          stroke={isAligned ? 'var(--primary)' : 'var(--border)'}
          stroke-width={isAligned ? '6' : '3'}
        />
        <circle cx="130" cy="130" r="88" fill="none" stroke="var(--border)" stroke-width="1" />

        <g style="transform: rotate({-heading}deg); transform-origin: 130px 130px; will-change: transform;">
          {#each ticks as deg}
            <line
              x1="130"
              y1="18"
              x2="130"
              y2={deg % 90 === 0 ? '30' : '24'}
              stroke={deg === 0 ? 'var(--danger)' : 'var(--text-muted)'}
              stroke-opacity={deg === 0 ? '1' : '0.45'}
              stroke-width={deg % 90 === 0 ? '3' : '1.5'}
              transform="rotate({deg} 130 130)"
            />
          {/each}
          <text x="130" y="46" text-anchor="middle" fill="var(--danger)" font-size="13" font-weight="700">U</text>
          <text x="215" y="135" text-anchor="middle" fill="var(--text-muted)" font-size="12" font-weight="600">T</text>
          <text x="130" y="224" text-anchor="middle" fill="var(--text-muted)" font-size="12" font-weight="600">S</text>
          <text x="45" y="135" text-anchor="middle" fill="var(--text-muted)" font-size="12" font-weight="600">B</text>
        </g>

        <g style="transform: rotate({needleRotation}deg); transform-origin: 130px 130px; will-change: transform;">
          <polygon
            points="130,36 120,130 130,118 140,130"
            fill={isAligned ? 'var(--primary)' : 'var(--gold)'}
          />
          <circle cx="130" cy="36" r="6" fill={isAligned ? 'var(--primary)' : 'var(--gold)'} />
        </g>

        <circle cx="130" cy="130" r="8" fill="var(--primary)" stroke="var(--surface)" stroke-width="2" />
      </svg>

      <div class="degree-readout">
        <strong>{Math.round(qiblaAngle)}°</strong>
        <span>dari Utara</span>
      </div>
    </div>
  </div>

  {#if needsIosPermission}
    <button class="perm-btn" onclick={enableIosCompass}>
      <Compass size={16} />
      <span>Aktifkan Sensor Kompas</span>
    </button>
  {/if}

  <div class={isAligned ? 'status-card aligned' : 'status-card'}>
    {#if isAligned}
      <strong>Tepat Menghadap Kiblat</strong>
      <p>Posisi perangkat sudah sejajar dengan arah Ka'bah.</p>
    {:else if sensorActive}
      <strong>Putar HP Hingga Jarum Emas ke Atas</strong>
      <p>Gerakkan HP membentuk angka 8 bila kompas perlu kalibrasi.</p>
    {:else}
      <strong>Arah Kiblat: {Math.round(qiblaAngle)}° dari Utara</strong>
      <p>Buka di HP dengan sensor kompas agar jarum berputar otomatis mengikuti arah hadap Anda.</p>
    {/if}
  </div>
</div>

<style>
  .qibla-page {
    padding: 20px 16px 96px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 18px;
  }

  .header {
    text-align: center;
  }

  .header h2 {
    font-size: 21px;
    font-weight: 800;
  }

  .header p {
    font-size: 13px;
    color: var(--text-muted);
    margin-top: 4px;
  }

  .compass-card {
    width: 100%;
    background: var(--surface);
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
    border-radius: 26px;
    padding: 22px 12px;
    display: grid;
    place-items: center;
  }

  .compass-wrap {
    position: relative;
    width: 260px;
    height: 260px;
    display: grid;
    place-items: center;
  }

  .compass-svg {
    width: 100%;
    height: 100%;
  }

  .degree-readout {
    position: absolute;
    bottom: 54px;
    display: flex;
    flex-direction: column;
    align-items: center;
    pointer-events: none;
  }

  .degree-readout strong {
    font-size: 20px;
    color: var(--primary-text);
  }

  .degree-readout span {
    font-size: 10px;
    color: var(--text-muted);
  }

  .perm-btn {
    display: flex;
    align-items: center;
    gap: 8px;
    background: var(--primary);
    color: #fff;
    padding: 10px 18px;
    border-radius: 999px;
    font-size: 13px;
    font-weight: 600;
  }

  .status-card {
    width: 100%;
    background: var(--surface);
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
    border-radius: 18px;
    padding: 16px;
    text-align: center;
  }

  .status-card.aligned {
    background: var(--primary-soft);
    border-color: var(--primary);
  }

  .status-card strong {
    display: block;
    font-size: 15px;
    margin-bottom: 4px;
  }

  .status-card p {
    font-size: 12px;
    color: var(--text-muted);
    line-height: 1.5;
  }
</style>
