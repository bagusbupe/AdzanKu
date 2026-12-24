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

export function computePrayerSchedule(lat, lon, now = new Date()) {
  const coords = new Coordinates(lat, lon);
  const params = getKemenagParams();
  const todayTimes = new PrayerTimes(coords, now, params);
  const nextPrayerEnum = todayTimes.nextPrayer(now);

  const enumMap = {
    fajr: Prayer.Fajr,
    sunrise: Prayer.Sunrise,
    dhuhr: Prayer.Dhuhr,
    asr: Prayer.Asr,
    maghrib: Prayer.Maghrib,
    isha: Prayer.Isha,
  };

  const items = PRAYER_META.map((meta) => {
    const time = todayTimes[meta.key];
    return {
      ...meta,
      time,
      formatted: formatTimeHHMM(time),
      isNext: nextPrayerEnum === enumMap[meta.key],
    };
  });

  // Target countdown berikutnya
  let nextItem = items.find((i) => i.time.getTime() > now.getTime());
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
