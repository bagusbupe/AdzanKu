<script>
  import { Clock, Compass, BookOpen, Sun, Moon, Monitor } from 'lucide-svelte';
  import PrayerTab from './components/PrayerTab.svelte';
  import QiblaTab from './components/QiblaTab.svelte';
  import DoaTab from './components/DoaTab.svelte';
  import { computePrayerSchedule } from './lib/prayer.js';

  let activeTab = $state('prayer');
  let themeMode = $state(localStorage.getItem('themeMode') || 'system'); // 'system' | 'light' | 'dark'
  let systemPrefersDark = $state(
    typeof window !== 'undefined' &&
      window.matchMedia('(prefers-color-scheme: dark)').matches
  );

  $effect(() => {
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const onChange = (e) => {
      systemPrefersDark = e.matches;
    };
    mq.addEventListener('change', onChange);
    return () => mq.removeEventListener('change', onChange);
  });

  let resolvedTheme = $derived(
    themeMode === 'system' ? (systemPrefersDark ? 'dark' : 'light') : themeMode
  );

  $effect(() => {
    document.documentElement.setAttribute('data-theme', resolvedTheme);
  });

  function cycleTheme() {
    const order = ['system', 'light', 'dark'];
    const next = order[(order.indexOf(themeMode) + 1) % order.length];
    themeMode = next;
    localStorage.setItem('themeMode', next);
  }

  let cityName = $state(localStorage.getItem('cityName') || 'Jakarta');
  let latitude = $state(parseFloat(localStorage.getItem('lat') || '-6.2088'));
  let longitude = $state(parseFloat(localStorage.getItem('lon') || '106.8456'));

  let alarmMap = $state(
    JSON.parse(
      localStorage.getItem('alarmMap') ||
        '{"fajr":true,"dhuhr":true,"asr":true,"maghrib":true,"isha":true}'
    )
  );

  let audioEl = $state(null);
  let isPlayingAdzan = $state(false);
  let lastTriggeredKey = $state('');

  function playAdzan(prayerKey = 'fajr') {
    if (window.AdzanNative) {
      window.AdzanNative.playTestAdzan();
      isPlayingAdzan = true;
      return;
    }
    const src = prayerKey === 'fajr' ? '/audio/adzan_jiharkah.mp3' : '/audio/adzan_reguler.m4a';
    if (audioEl) {
      audioEl.pause();
    }
    audioEl = new Audio(src);
    audioEl.addEventListener('ended', () => {
      isPlayingAdzan = false;
    });
    audioEl.currentTime = 0;
    audioEl
      .play()
      .then(() => {
        isPlayingAdzan = true;
      })
      .catch(() => {
        isPlayingAdzan = false;
      });
  }

  function stopAdzan() {
    if (window.AdzanNative) {
      window.AdzanNative.stopAdzan();
    }
    if (audioEl) {
      audioEl.pause();
      audioEl.currentTime = 0;
    }
    isPlayingAdzan = false;
  }

  function syncNativeAlarms() {
    if (!window.AdzanNative) return;
    const now = new Date();
    const { items } = computePrayerSchedule(latitude, longitude, now);
    const tomorrow = new Date(now);
    tomorrow.setDate(tomorrow.getDate() + 1);
    const tomorrowSchedule = computePrayerSchedule(latitude, longitude, tomorrow);

    items.forEach((item, idx) => {
      if (!item.hasAdzan) return;
      const code = 200 + idx;
      if (!alarmMap[item.key]) {
        window.AdzanNative.cancelPrayer(code);
        return;
      }
      const targetTime =
        item.time.getTime() > now.getTime() + 2000
          ? item.time.getTime()
          : tomorrowSchedule.items[idx].time.getTime();
      window.AdzanNative.schedulePrayer(code, item.key, item.label, targetTime);
    });
  }

  function toggleAlarm(key) {
    alarmMap = { ...alarmMap, [key]: !alarmMap[key] };
    localStorage.setItem('alarmMap', JSON.stringify(alarmMap));
    syncNativeAlarms();
  }

  function selectCity(city) {
    cityName = city.name;
    latitude = city.lat;
    longitude = city.lon;
    localStorage.setItem('cityName', cityName);
    localStorage.setItem('lat', String(latitude));
    localStorage.setItem('lon', String(longitude));
    syncNativeAlarms();
  }

  async function refreshGps() {
    if (!('geolocation' in navigator)) return;
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        latitude = pos.coords.latitude;
        longitude = pos.coords.longitude;
        localStorage.setItem('lat', String(latitude));
        localStorage.setItem('lon', String(longitude));
        try {
          const res = await fetch(
            `https://nominatim.openstreetmap.org/reverse?format=json&lat=${latitude}&lon=${longitude}`
          );
          const data = await res.json();
          const addr = data?.address;
          cityName = addr?.city || addr?.town || addr?.county || addr?.state || 'Lokasi GPS';
          localStorage.setItem('cityName', cityName);
        } catch {
          cityName = 'Lokasi GPS';
          localStorage.setItem('cityName', cityName);
        }
        syncNativeAlarms();
      },
      () => {},
      { enableHighAccuracy: false, timeout: 10000 }
    );
  }

  $effect(() => {
    syncNativeAlarms();
    refreshGps();
    if ('Notification' in window && Notification.permission === 'default') {
      Notification.requestPermission().catch(() => {});
    }
  });

  $effect(() => {
    const id = setInterval(() => {
      const now = new Date();
      const { items } = computePrayerSchedule(latitude, longitude, now);
      const nowHHMM = now.toLocaleTimeString('id-ID', {
        hour: '2-digit',
        minute: '2-digit',
        hour12: false,
      });
      const todayKey = now.toDateString();

      for (const item of items) {
        if (item.hasAdzan && alarmMap[item.key] && item.formatted === nowHHMM) {
          const triggerId = `${todayKey}_${item.key}`;
          if (lastTriggeredKey !== triggerId) {
            lastTriggeredKey = triggerId;
            playAdzan(item.key);
            if ('Notification' in window && Notification.permission === 'granted') {
              const subText =
                item.key === 'fajr'
                  ? 'Adzan Subuh (Jiharkah) sedang berkumandang'
                  : 'Adzan sedang berkumandang';
              new Notification(`Waktu Sholat ${item.label} Telah Tiba`, {
                body: subText,
                icon: '/icon.svg',
              });
            }
          }
        }
      }
    }, 1000);
    return () => clearInterval(id);
  });

  let themeLabel = $derived(
    themeMode === 'system' ? 'Auto' : themeMode === 'light' ? 'Terang' : 'Gelap'
  );
</script>

<header class="topbar">
  <div class="brand">
    <span class="brand-dot"></span>
    <span>Adzan &amp; Kiblat</span>
  </div>
  <button class="theme-pill" onclick={cycleTheme} title="Ganti Tema (Auto / Terang / Gelap)">
    {#if themeMode === 'system'}
      <Monitor size={14} />
    {:else if themeMode === 'light'}
      <Sun size={14} />
    {:else}
      <Moon size={14} />
    {/if}
    <span>{themeLabel}</span>
  </button>
</header>

<main>
  {#if activeTab === 'prayer'}
    <PrayerTab
      {cityName}
      {latitude}
      {longitude}
      {alarmMap}
      {isPlayingAdzan}
      onToggleAlarm={toggleAlarm}
      onRefreshGps={refreshGps}
      onSelectCity={selectCity}
      onPlayAdzan={playAdzan}
      onStopAdzan={stopAdzan}
    />
  {:else if activeTab === 'qibla'}
    <QiblaTab {cityName} {latitude} {longitude} />
  {:else}
    <DoaTab />
  {/if}
</main>

<nav class="bottom-nav">
  <button
    class={activeTab === 'prayer' ? 'nav-btn active' : 'nav-btn'}
    onclick={() => (activeTab = 'prayer')}
  >
    <Clock size={20} />
    <span>Jadwal</span>
  </button>
  <button
    class={activeTab === 'qibla' ? 'nav-btn active' : 'nav-btn'}
    onclick={() => (activeTab = 'qibla')}
  >
    <Compass size={20} />
    <span>Kiblat</span>
  </button>
  <button
    class={activeTab === 'doa' ? 'nav-btn active' : 'nav-btn'}
    onclick={() => (activeTab = 'doa')}
  >
    <BookOpen size={20} />
    <span>Doa</span>
  </button>
</nav>

<style>
  .topbar {
    position: sticky;
    top: 0;
    z-index: 30;
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: var(--nav-bg);
    backdrop-filter: blur(14px);
    border-bottom: 1px solid var(--border);
  }

  .brand {
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 700;
    font-size: 16px;
    letter-spacing: -0.2px;
  }

  .brand-dot {
    width: 10px;
    height: 10px;
    border-radius: 50%;
    background: var(--primary);
    box-shadow: 0 0 0 4px var(--primary-soft);
  }

  .theme-pill {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 6px 12px;
    border-radius: 999px;
    background: var(--surface-2);
    border: 1px solid var(--border);
    font-size: 12px;
    font-weight: 600;
    color: var(--text);
  }

  .bottom-nav {
    position: fixed;
    bottom: 0;
    left: 50%;
    transform: translateX(-50%);
    width: 100%;
    max-width: 480px;
    height: 68px;
    background: var(--nav-bg);
    backdrop-filter: blur(16px);
    border-top: 1px solid var(--border);
    display: flex;
    justify-content: space-around;
    align-items: center;
    z-index: 40;
    padding: 0 12px;
  }

  .nav-btn {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    font-size: 11px;
    font-weight: 600;
    color: var(--text-muted);
    padding: 7px 20px;
    border-radius: 14px;
    transition: all 0.2s ease;
  }

  .nav-btn.active {
    color: var(--primary-text);
    background: var(--primary-soft);
  }
</style>
