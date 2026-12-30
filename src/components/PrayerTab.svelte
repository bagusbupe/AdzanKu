<script>
  import { MapPin, RefreshCw, Square, ChevronDown, CalendarDays } from 'lucide-svelte';
  import {
    PRESET_CITIES,
    computePrayerSchedule,
    getHijriDateString,
    getImsakiyah30Days,
    isRamadhanSeason,
  } from '../lib/prayer.js';

  let {
    cityName,
    latitude,
    longitude,
    alarmMap,
    isPlayingAdzan,
    onToggleAlarm,
    onRefreshGps,
    onSelectCity,
    onPlayAdzan,
    onStopAdzan,
  } = $props();

  let now = $state(new Date());
  let showCityModal = $state(false);
  let showImsakiyahModal = $state(false);

  $effect(() => {
    const id = setInterval(() => {
      now = new Date();
    }, 1000);
    return () => clearInterval(id);
  });

  let showImsak = $derived(isRamadhanSeason(now));
  let schedule = $derived(computePrayerSchedule(latitude, longitude, now));
  let visibleItems = $derived(
    showImsak ? schedule.items : schedule.items.filter((i) => i.key !== 'imsak')
  );
  let imsakiyahRows = $derived(
    showImsakiyahModal ? getImsakiyah30Days(latitude, longitude, now) : []
  );

  let countdown = $derived.by(() => {
    const diffSec = Math.max(
      0,
      Math.floor((schedule.nextItem.time.getTime() - now.getTime()) / 1000)
    );
    const h = String(Math.floor(diffSec / 3600)).padStart(2, '0');
    const m = String(Math.floor((diffSec % 3600) / 60)).padStart(2, '0');
    const s = String(diffSec % 60).padStart(2, '0');
    return `${h}:${m}:${s}`;
  });

  let clockStr = $derived(
    now.toLocaleTimeString('id-ID', {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    })
  );

  let dateStr = $derived(
    now.toLocaleDateString('id-ID', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    })
  );

  let hijriStr = $derived(getHijriDateString(now));
</script>

<div class="page">
  <div class="hero">
    <div class="hero-top">
      <button class="pill-btn" onclick={() => (showCityModal = true)}>
        <MapPin size={14} color="#E0B94B" />
        <span>{cityName}</span>
        <ChevronDown size={14} />
      </button>
      <button class="icon-btn" onclick={onRefreshGps} title="Perbarui Lokasi GPS">
        <RefreshCw size={15} />
      </button>
    </div>

    <div class="clock">{clockStr}</div>
    <div class="date">{dateStr}</div>
    {#if hijriStr}
      <div class="hijri-date">{hijriStr}</div>
    {/if}

    <div class="countdown-box">
      <div>
        <div class="cd-label">Menuju {schedule.nextItem.label}</div>
        <div class="cd-sub">Kemenag RI (Ihtiyat +2m)</div>
      </div>
      <div class="cd-time">-{countdown}</div>
    </div>
  </div>

  {#if isPlayingAdzan}
    <button class="audio-btn playing" onclick={onStopAdzan}>
      <Square size={15} />
      <span>Hentikan Adzan</span>
    </button>
  {/if}

  <div class="section-row">
    <div class="section-title">
      {showImsak ? 'Jadwal Sholat & Imsak' : 'Jadwal Sholat Hari Ini'}
    </div>
    {#if showImsak}
      <button class="imsakiyah-btn" onclick={() => (showImsakiyahModal = true)}>
        <CalendarDays size={14} />
        <span>Imsakiyah 30 Hari</span>
      </button>
    {/if}
  </div>

  <div class="prayer-list">
    {#each visibleItems as item (item.key)}
      <div class={item.isNext ? 'prayer-card next' : 'prayer-card'}>
        <div class="prayer-left">
          <div class="prayer-name">{item.label}</div>
          {#if item.isNext}
            <span class="badge-next">Berikutnya</span>
          {/if}
        </div>
        <div class="prayer-right">
          <div class="prayer-time">{item.formatted}</div>
          {#if item.hasAdzan}
            <button
              type="button"
              role="switch"
              aria-checked={!!alarmMap[item.key]}
              aria-label={`Alarm ${item.label}`}
              class={alarmMap[item.key] ? 'switch on' : 'switch'}
              onclick={() => onToggleAlarm(item.key)}
            >
              <span class="switch-knob"></span>
            </button>
          {/if}
        </div>
      </div>
    {/each}
  </div>
</div>

{#if showCityModal}
  <div class="modal-backdrop" role="presentation" onclick={() => (showCityModal = false)}>
    <div
      class="modal"
      role="dialog"
      tabindex="-1"
      onclick={(e) => e.stopPropagation()}
      onkeydown={(e) => e.key === 'Escape' && (showCityModal = false)}
    >
      <div class="modal-title">Pilih Kota Manual</div>
      <div class="city-list">
        {#each PRESET_CITIES as city}
          <button
            class="city-item"
            onclick={() => {
              onSelectCity(city);
              showCityModal = false;
            }}
          >
            <MapPin size={15} />
            <span>{city.name}</span>
          </button>
        {/each}
      </div>
      <button class="modal-close" onclick={() => (showCityModal = false)}>Tutup</button>
    </div>
  </div>
{/if}

{#if showImsakiyahModal}
  <div class="modal-backdrop" role="presentation" onclick={() => (showImsakiyahModal = false)}>
    <div
      class="modal modal-wide"
      role="dialog"
      tabindex="-1"
      onclick={(e) => e.stopPropagation()}
      onkeydown={(e) => e.key === 'Escape' && (showImsakiyahModal = false)}
    >
      <div class="modal-title">Jadwal Imsakiyah 30 Hari ({cityName})</div>
      <div class="table-wrap">
        <table class="imsak-table">
          <thead>
            <tr>
              <th>Tgl</th>
              <th>Imsak</th>
              <th>Subuh</th>
              <th>Dzuhur</th>
              <th>Ashar</th>
              <th>Maghrib</th>
              <th>Isya</th>
            </tr>
          </thead>
          <tbody>
            {#each imsakiyahRows as row}
              <tr>
                <td>
                  <div class="tgl-main">{row.dayLabel}</div>
                  <div class="tgl-hijri">{row.hijri}</div>
                </td>
                <td class="col-imsak">{row.imsak}</td>
                <td>{row.fajr}</td>
                <td>{row.dhuhr}</td>
                <td>{row.asr}</td>
                <td class="col-maghrib">{row.maghrib}</td>
                <td>{row.isha}</td>
              </tr>
            {/each}
          </tbody>
        </table>
      </div>
      <button class="modal-close" onclick={() => (showImsakiyahModal = false)}>Tutup</button>
    </div>
  </div>
{/if}

<style>
  .page {
    padding: 16px 16px 96px;
    display: flex;
    flex-direction: column;
    gap: 14px;
  }

  .hero {
    background: var(--hero-grad);
    color: #ffffff;
    border-radius: 24px;
    padding: 20px;
    box-shadow: var(--shadow);
  }

  .hero-top {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
  }

  .pill-btn {
    display: flex;
    align-items: center;
    gap: 6px;
    background: rgba(255, 255, 255, 0.16);
    padding: 7px 13px;
    border-radius: 999px;
    font-size: 13px;
    font-weight: 600;
    color: #ffffff;
  }

  .icon-btn {
    width: 34px;
    height: 34px;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.16);
    display: grid;
    place-items: center;
    color: #ffffff;
  }

  .clock {
    font-size: 40px;
    font-weight: 800;
    letter-spacing: -0.5px;
    line-height: 1.08;
    font-variant-numeric: tabular-nums;
  }

  .date {
    font-size: 13px;
    color: rgba(255, 255, 255, 0.86);
    margin-top: 4px;
    text-transform: capitalize;
  }

  .hijri-date {
    font-size: 12px;
    color: #f0cb63;
    font-weight: 600;
    margin-top: 2px;
  }

  .countdown-box {
    margin-top: 16px;
    background: rgba(0, 0, 0, 0.22);
    border-radius: 16px;
    padding: 12px 14px;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .cd-label {
    font-size: 13px;
    font-weight: 700;
    color: #f0cb63;
  }

  .cd-sub {
    font-size: 11px;
    color: rgba(255, 255, 255, 0.72);
  }

  .cd-time {
    font-size: 20px;
    font-weight: 800;
    font-variant-numeric: tabular-nums;
  }

  .audio-btn {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    background: rgba(217, 67, 67, 0.12);
    border: 1px solid var(--danger);
    color: var(--danger);
    padding: 13px;
    border-radius: 16px;
    font-size: 14px;
    font-weight: 600;
  }

  .section-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 4px;
  }

  .section-title {
    font-size: 13px;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 0.6px;
    color: var(--text-muted);
  }

  .imsakiyah-btn {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    font-weight: 600;
    color: var(--primary-text);
    background: var(--primary-soft);
    padding: 6px 11px;
    border-radius: 999px;
  }

  .prayer-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .prayer-card {
    background: var(--surface);
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
    border-radius: 18px;
    padding: 14px 16px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    transition: border-color 0.2s ease, background-color 0.2s ease;
  }

  .prayer-card.next {
    background: var(--primary-soft);
    border-color: var(--primary);
  }

  .prayer-left {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .prayer-name {
    font-size: 16px;
    font-weight: 600;
  }

  .badge-next {
    font-size: 10px;
    font-weight: 700;
    background: var(--gold-soft);
    color: var(--gold);
    padding: 3px 9px;
    border-radius: 999px;
  }

  .prayer-right {
    display: flex;
    align-items: center;
    gap: 14px;
  }

  .prayer-time {
    font-size: 17px;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
  }

  .switch {
    width: 44px;
    height: 24px;
    border-radius: 999px;
    background: var(--switch-off);
    padding: 2px;
    display: flex;
    align-items: center;
    transition: background-color 0.2s ease;
  }

  .switch.on {
    background: var(--primary);
  }

  .switch-knob {
    width: 20px;
    height: 20px;
    border-radius: 50%;
    background: var(--switch-knob);
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.25);
    transform: translateX(0);
    transition: transform 0.2s ease;
  }

  .switch.on .switch-knob {
    transform: translateX(20px);
  }

  .modal-backdrop {
    position: fixed;
    inset: 0;
    background: rgba(0, 0, 0, 0.55);
    backdrop-filter: blur(4px);
    display: grid;
    place-items: center;
    padding: 16px;
    z-index: 50;
  }

  .modal {
    width: 100%;
    max-width: 360px;
    background: var(--surface);
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
    border-radius: 22px;
    padding: 18px;
  }

  .modal-wide {
    max-width: 450px;
  }

  .modal-title {
    font-size: 16px;
    font-weight: 700;
    margin-bottom: 12px;
  }

  .city-list {
    max-height: 280px;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .city-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 11px 12px;
    border-radius: 12px;
    background: var(--surface-2);
    font-size: 14px;
    font-weight: 500;
    text-align: left;
    color: var(--text);
  }

  .table-wrap {
    max-height: 360px;
    overflow: auto;
    border-radius: 12px;
    border: 1px solid var(--border);
  }

  .imsak-table {
    width: 100%;
    border-collapse: collapse;
    font-size: 11px;
    text-align: center;
    font-variant-numeric: tabular-nums;
  }

  .imsak-table th {
    position: sticky;
    top: 0;
    background: var(--surface-2);
    padding: 8px 4px;
    font-weight: 700;
    color: var(--text-muted);
    border-bottom: 1px solid var(--border);
  }

  .imsak-table td {
    padding: 8px 4px;
    border-bottom: 1px solid var(--border);
  }

  .tgl-main {
    font-weight: 600;
    white-space: nowrap;
  }

  .tgl-hijri {
    font-size: 9px;
    color: var(--text-muted);
    white-space: nowrap;
  }

  .col-imsak {
    font-weight: 700;
    color: var(--primary-text);
  }

  .col-maghrib {
    font-weight: 700;
    color: var(--gold);
  }

  .modal-close {
    margin-top: 12px;
    width: 100%;
    padding: 10px;
    border-radius: 12px;
    background: var(--surface-2);
    font-weight: 600;
  }
</style>
