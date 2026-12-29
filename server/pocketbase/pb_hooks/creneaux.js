// BEAUTIZY — créneaux libres d'un salon (chargé par creneaux.pb.js et reservations_commandes.js).
//
// Un créneau est libre quand :
// - le salon travaille ce jour-là (champ workingDays, ex. « Sam,Dim,Lun,Mar,Mer,Jeu ») ;
// - la prestation entière tient dans ses horaires (champ openingHours, ex. « 09:00 - 20:00 » ou
//   « 09:00-12:00 / 14:00-19:00 ») ;
// - moins de « seats » clientes sont déjà là à chaque instant de la prestation (rendez-vous en
//   attente, confirmés ou effectués ; les refusés et annulés libèrent la place) ;
// - aujourd'hui, l'heure est au moins une heure plus tard que maintenant (heure d'Algérie).
// Sans horaires lisibles : 9 h – 18 h 30. Sans jours lisibles : tous les jours.
// La réponse ne donne que des heures libres, jamais qui a réservé.

const STEP_MINUTES = 30;
const LEAD_MINUTES = 60;
const DAYS_AHEAD = 60;
const DEFAULT_RANGES = [[9 * 60, 18 * 60 + 30]];
const KEY = /^[A-Za-z0-9_-]{1,60}$/;
const DAY = /^\d{4}-\d{2}-\d{2}$/;
const TIME = /^([01]\d|2[0-3]):([0-5]\d)$/;

function text(v) {
  if (v === null || v === undefined) return "";
  return String(v).trim();
}

/** Plages d'ouverture en minutes depuis minuit : [[540, 1200]] pour « 09:00 - 20:00 ». */
function parseHours(raw) {
  const value = text(raw);
  const times = [];
  const re = /(\d{1,2})\s*[:hH.]\s*(\d{2})?/g;
  let m;
  while ((m = re.exec(value)) !== null) {
    const h = Number(m[1]);
    const min = m[2] ? Number(m[2]) : 0;
    if (h > 24 || min > 59 || (h === 24 && min > 0)) continue;
    times.push(h * 60 + min);
  }
  const ranges = [];
  for (let i = 0; i + 1 < times.length; i += 2) {
    if (times[i + 1] > times[i]) ranges.push([times[i], times[i + 1]]);
  }
  return ranges.length > 0 ? ranges : DEFAULT_RANGES;
}

const LATIN_DAYS = {
  dim: 0, sun: 0, lun: 1, mon: 1, mar: 2, tue: 2, mer: 3, wed: 3,
  jeu: 4, thu: 4, ven: 5, fri: 5, sam: 6, sat: 6,
};
const ARABIC_DAYS = [["احد", 0], ["أحد", 0], ["اثن", 1], ["إثن", 1], ["ثلاث", 2], ["ربع", 3], ["خميس", 4], ["جمع", 5], ["سبت", 6]];

/** Jours de travail (0 = dimanche … 6 = samedi), ou null quand rien n'est lisible (tous les jours). */
function parseDays(raw) {
  const tokens = text(raw).toLowerCase().split(/[\s,;/|\-–]+/).filter((t) => t.length > 0);
  const days = {};
  let found = false;
  for (const t of tokens) {
    const latin = LATIN_DAYS[t.slice(0, 3)];
    if (latin !== undefined) { days[latin] = true; found = true; continue; }
    for (const [part, d] of ARABIC_DAYS) {
      if (t.indexOf(part) >= 0) { days[d] = true; found = true; break; }
    }
  }
  return found ? days : null;
}

/** 0 = dimanche … 6 = samedi, pour « AAAA-MM-JJ ». */
function weekday(day) {
  return new Date(day + "T12:00:00Z").getUTCDay();
}

/** Maintenant en Algérie (UTC+1, sans heure d'été) : jour « AAAA-MM-JJ » et minutes depuis minuit. */
function algeriaNow(nowMs) {
  const d = new Date((nowMs === undefined ? Date.now() : nowMs) + 3600000);
  return { day: d.toISOString().slice(0, 10), minutes: d.getUTCHours() * 60 + d.getUTCMinutes() };
}

function algeriaDay(offsetDays) {
  return new Date(Date.now() + 3600000 + offsetDays * 86400000).toISOString().slice(0, 10);
}

function toMinutes(time) {
  const m = TIME.exec(text(time));
  return m ? Number(m[1]) * 60 + Number(m[2]) : -1;
}

function toTime(minutes) {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
}

/** Durée utilisée pour occuper l'agenda : au moins 5 minutes, 30 si elle n'est pas connue. */
function duration(minutes) {
  const n = Number(minutes) || 0;
  return n >= 5 ? Math.min(n, 600) : 30;
}

/** Nombre de clientes reçues en même temps : 1 par défaut. */
function seatsOf(salon) {
  const n = salon.getInt("seats");
  return n >= 1 ? Math.min(n, 20) : 1;
}

/** Rendez-vous qui occupent l'agenda ce jour-là : [[début, fin], …] en minutes. */
function busyRanges(app, salonId, day) {
  const rows = app.findRecordsByFilter(
    "salonBookings",
    "salon = {:s} && day = {:d} && (status = 'PENDING' || status = 'CONFIRMED' || status = 'DONE')",
    "",
    500,
    0,
    { s: salonId, d: day }
  );
  const busy = [];
  for (const r of rows) {
    const start = toMinutes(r.get("time"));
    if (start >= 0) busy.push([start, start + duration(r.getInt("durationMinutes"))]);
  }
  return busy;
}

/** Vrai si moins de [seats] rendez-vous occupent chaque instant de [start, end). */
function fits(busy, start, end, seats) {
  for (let t = start; t < end; t += 5) {
    let count = 0;
    for (const b of busy) if (b[0] <= t && t < b[1]) count++;
    if (count >= seats) return false;
  }
  return true;
}

/**
 * Pourquoi l'heure [startMinutes] ne convient pas, ou "" si elle est libre. [hours] et [days] sont
 * les champs du salon, [busy] les rendez-vous du jour, [now] l'heure d'Algérie.
 */
function problemFor(hours, days, seats, busy, day, startMinutes, serviceMinutes, now) {
  if (startMinutes < 0) return "Choisissez une heure.";
  const workDays = parseDays(days);
  if (workDays && !workDays[weekday(day)]) return "Le salon ne travaille pas ce jour-là.";
  const end = startMinutes + duration(serviceMinutes);
  const inside = parseHours(hours).some((r) => r[0] <= startMinutes && end <= r[1]);
  if (!inside) return "Cette heure est en dehors des horaires du salon.";
  if (day < now.day || (day === now.day && startMinutes < now.minutes + LEAD_MINUTES)) {
    return "Cette heure est déjà passée ou trop proche : choisissez au moins une heure plus tard.";
  }
  if (!fits(busy, startMinutes, end, seats)) return "Ce créneau vient d'être pris. Choisissez une autre heure.";
  return "";
}

/** Heures libres « HH:MM », toutes les 30 minutes, dans les horaires du salon. */
function freeTimes(hours, days, seats, busy, day, serviceMinutes, now) {
  const workDays = parseDays(days);
  if (workDays && !workDays[weekday(day)]) return [];
  const length = duration(serviceMinutes);
  const out = [];
  for (const r of parseHours(hours)) {
    for (let t = r[0]; t + length <= r[1]; t += STEP_MINUTES) {
      if (problemFor(hours, days, seats, busy, day, t, serviceMinutes, now) === "") out.push(toTime(t));
    }
  }
  return out;
}

function approved(app, uid) {
  try {
    app.findFirstRecordByFilter("proApplications", "applicant = {:u} && status = 'APPROVED'", { u: uid });
    return true;
  } catch (_) {
    return false;
  }
}

/** Réponse de GET /api/beautizy/creneaux/{salon}?day=AAAA-MM-JJ&service=clé. */
function slotsFor(app, salonId, day, serviceKey) {
  const id = text(salonId);
  if (!KEY.test(id)) throw new BadRequestError("Salon inconnu.");
  let salon;
  try { salon = app.findRecordById("salons", id); } catch (_) { throw new NotFoundError("Ce salon n'existe plus."); }
  if (text(salon.get("kind")) !== "PROFESSIONAL" || !approved(app, text(salon.get("owner")))) {
    throw new BadRequestError("Ce salon ne prend pas de rendez-vous.");
  }
  if (!salon.getBool("bookingOpen")) throw new BadRequestError("Ce salon ne prend pas de réservations en ce moment.");
  const d = text(day);
  if (!DAY.test(d) || d < algeriaDay(0) || d > algeriaDay(DAYS_AHEAD)) {
    throw new BadRequestError("Choisissez une date entre aujourd'hui et les " + DAYS_AHEAD + " prochains jours.");
  }
  const key = text(serviceKey);
  if (!KEY.test(key)) throw new BadRequestError("Prestation inconnue.");
  let service;
  try {
    service = app.findFirstRecordByFilter("salonServices", "owner = {:o} && localKey = {:k}", { o: text(salon.get("owner")), k: key });
  } catch (_) {
    throw new BadRequestError("Cette prestation n'existe plus.");
  }
  if (!service.getBool("available")) throw new BadRequestError("Cette prestation n'est pas disponible en ce moment.");
  const minutes = service.getInt("durationMinutes");
  const slots = freeTimes(salon.get("openingHours"), salon.get("workingDays"), seatsOf(salon),
    busyRanges(app, salon.id, d), d, minutes, algeriaNow());
  return {
    day: d,
    durationMinutes: duration(minutes),
    autoConfirm: salon.getBool("autoConfirm"),
    slots: slots,
  };
}

/** Pour une nouvelle réservation : le message d'erreur, ou "" si l'heure est libre. */
function checkBookingTime(app, salon, day, time, serviceMinutes) {
  return problemFor(salon.get("openingHours"), salon.get("workingDays"), seatsOf(salon),
    busyRanges(app, salon.id, day), day, toMinutes(time), serviceMinutes, algeriaNow());
}

module.exports = {
  parseHours, parseDays, weekday, algeriaNow, toMinutes, toTime, fits, problemFor, freeTimes,
  slotsFor, checkBookingTime,
};
