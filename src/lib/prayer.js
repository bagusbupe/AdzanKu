import {
  Coordinates,
  CalculationMethod,
  Madhab,
  PrayerTimes,
  Qibla,
  Prayer,
} from 'adhan';

export const PRESET_CITIES = [
  { name: 'Jakarta', lat: -6.2088, lon: 106.8456 },
  { name: 'Bandung', lat: -6.9175, lon: 107.6191 },
  { name: 'Surabaya', lat: -7.2575, lon: 112.7521 },
  { name: 'Yogyakarta', lat: -7.7956, lon: 110.3695 },
  { name: 'Semarang', lat: -6.9667, lon: 110.4167 },
  { name: 'Medan', lat: 3.5952, lon: 98.6722 },
  { name: 'Makassar', lat: -5.1477, lon: 119.4327 },
  { name: 'Palembang', lat: -2.9761, lon: 104.7754 },
  { name: 'Denpasar', lat: -8.6705, lon: 115.2126 },
  { name: 'Balikpapan', lat: -1.2379, lon: 116.8529 },
];

export const PRAYER_META = [
  { key: 'imsak', label: 'Imsak', hasAdzan: false },
  { key: 'fajr', label: 'Subuh', hasAdzan: true },
  { key: 'sunrise', label: 'Terbit', hasAdzan: false },
  { key: 'dhuhr', label: 'Dzuhur', hasAdzan: true },
  { key: 'asr', label: 'Ashar', hasAdzan: true },
  { key: 'maghrib', label: 'Maghrib', hasAdzan: true },
  { key: 'isha', label: 'Isya', hasAdzan: true },
];

function getKemenagParams() {
  const params = CalculationMethod.Singapore();
  params.fajrAngle = 20;
  params.ishaAngle = 18;
  params.madhab = Madhab.Shafi;
  // Ihtiyat +2 menit standar Kemenag RI
  params.adjustments.fajr = 2;
  params.adjustments.dhuhr = 2;
  params.adjustments.asr = 2;
  params.adjustments.maghrib = 2;
  params.adjustments.isha = 2;
  return params;
}

export function getQiblaAngle(lat, lon) {
  return Qibla(new Coordinates(lat, lon));
}

export function formatTimeHHMM(date) {
  return date.toLocaleTimeString('id-ID', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });
}

const HIJRI_MONTHS = [
  'Muharram',
  'Safar',
  'Rabiul Awal',
  'Rabiul Akhir',
  'Jumadil Awal',
  'Jumadil Akhir',
  'Rajab',
  'Syaban',
  'Ramadhan',
  'Syawal',
  'Zulkaidah',
  'Zulhijah',
];

function getHijriParts(date) {
  const d = date.getDate();
  const m = date.getMonth() + 1;
  const y = date.getFullYear();
  let jd =
    Math.floor((1461 * (y + 4800 + Math.floor((m - 14) / 12))) / 4) +
    Math.floor((367 * (m - 2 - 12 * Math.floor((m - 14) / 12))) / 12) -
    Math.floor((3 * Math.floor((y + 4900 + Math.floor((m - 14) / 12)) / 100)) / 4) +
    d -
    32075;
  let l = jd - 1948440 + 10632;
  const n = Math.floor((l - 1) / 10631);
  l = l - 10631 * n + 354;
  const j =
    Math.floor((10985 - l) / 5316) * Math.floor((50 * l) / 17719) +
    Math.floor(l / 5670) * Math.floor((43 * l) / 15238);
  l =
    l -
    Math.floor((30 - j) / 15) * Math.floor((17719 * j) / 50) -
    Math.floor(j / 16) * Math.floor((15238 * j) / 43) +
    29;
  const hMonth = Math.floor((24 * l) / 709);
  const hDay = l - Math.floor((709 * hMonth) / 24);
  const hYear = 30 * n + j - 30;
  return { hDay, hMonth, hYear };
}

function toHijriFallback(date) {
  const { hDay, hMonth, hYear } = getHijriParts(date);
  return `${hDay} ${HIJRI_MONTHS[hMonth - 1] || ''} ${hYear} H`;
}

/**
 * Tampilkan Imsak & Imsakiyah mulai H-5 Ramadhan (25 Syaban) sampai akhir Ramadhan.
 */
export function isRamadhanSeason(date = new Date()) {
  const { hDay, hMonth } = getHijriParts(date);
  return hMonth === 9 || (hMonth === 8 && hDay >= 25);
}

export function getHijriDateString(date = new Date()) {
  try {
    const formatted = new Intl.DateTimeFormat('id-ID-u-ca-islamic-umalqura', {
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    }).format(date);
    // Pastikan hasil benar-benar Hijriah (bukan fallback Masehi di WebView lama)
    if (formatted && /H$/i.test(formatted.trim())) {
      return formatted;
    }
  } catch {
    // Gunakan perhitungan matematis jika Intl tidak didukung
  }
  return toHijriFallback(date);
}

export function computePrayerSchedule(lat, lon, now = new Date()) {
  const coords = new Coordinates(lat, lon);
  const params = getKemenagParams();
  const todayTimes = new PrayerTimes(coords, now, params);
  const nextPrayerEnum = todayTimes.nextPrayer(now);

  const imsakTime = new Date(todayTimes.fajr.getTime() - 10 * 60 * 1000);

  const enumMap = {
    fajr: Prayer.Fajr,
    sunrise: Prayer.Sunrise,
    dhuhr: Prayer.Dhuhr,
    asr: Prayer.Asr,
    maghrib: Prayer.Maghrib,
    isha: Prayer.Isha,
  };

  const items = PRAYER_META.map((meta) => {
    const time = meta.key === 'imsak' ? imsakTime : todayTimes[meta.key];
    return {
      ...meta,
      time,
      formatted: formatTimeHHMM(time),
      isNext: meta.key !== 'imsak' && nextPrayerEnum === enumMap[meta.key],
    };
  });

  // Target countdown berikutnya (abaikan imsak jika subuh lebih relevan, atau ikuti sholat)
  let nextItem = items.find((i) => i.key !== 'imsak' && i.time.getTime() > now.getTime());
  if (!nextItem) {
    const tomorrow = new Date(now);
    tomorrow.setDate(tomorrow.getDate() + 1);
    const tomorrowTimes = new PrayerTimes(coords, tomorrow, params);
    nextItem = {
      key: 'fajr',
      label: 'Subuh',
      hasAdzan: true,
      time: tomorrowTimes.fajr,
      formatted: formatTimeHHMM(tomorrowTimes.fajr),
      isNext: true,
    };
  }

  return { items, nextItem };
}

export function getImsakiyah30Days(lat, lon, startDate = new Date()) {
  const coords = new Coordinates(lat, lon);
  const params = getKemenagParams();
  const rows = [];

  for (let i = 0; i < 30; i++) {
    const d = new Date(startDate);
    d.setDate(d.getDate() + i);
    const times = new PrayerTimes(coords, d, params);
    const imsak = new Date(times.fajr.getTime() - 10 * 60 * 1000);
    rows.push({
      dayLabel: d.toLocaleDateString('id-ID', { day: '2-digit', month: 'short' }),
      hijri: getHijriDateString(d).replace(/\s*H$/i, ''),
      imsak: formatTimeHHMM(imsak),
      fajr: formatTimeHHMM(times.fajr),
      dhuhr: formatTimeHHMM(times.dhuhr),
      asr: formatTimeHHMM(times.asr),
      maghrib: formatTimeHHMM(times.maghrib),
      isha: formatTimeHHMM(times.isha),
    });
  }
  return rows;
}
