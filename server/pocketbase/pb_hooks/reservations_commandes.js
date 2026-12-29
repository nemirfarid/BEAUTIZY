// BEAUTIZY — vérifications des réservations et commandes (chargé par reservations_commandes.pb.js).
//
// Le serveur remplit lui-même le nom et le prix de la prestation, les produits et le total d'une
// commande, à partir de ce que le professionnel a publié : l'appli n'envoie que des identifiants.

const KEY = /^[A-Za-z0-9_-]{1,60}$/;
const MAX_PENDING_PER_SALON = 5;
const MAX_LINES = 20;
const MAX_QTY = 20;
const BOOKING_DAYS_AHEAD = 60;

function fail(message) {
  throw new BadRequestError(message);
}

function text(v) {
  if (v === null || v === undefined) return "";
  return String(v).trim();
}

function approved(app, uid) {
  try {
    app.findFirstRecordByFilter("proApplications", "applicant = {:u} && status = 'APPROVED'", { u: uid });
    return true;
  } catch (_) {
    return false;
  }
}

/** Le salon visé, encore validé, qui n'est pas celui de la cliente. */
function targetSalon(app, record, authId) {
  const salonId = text(record.get("salon"));
  if (!salonId) fail("Salon manquant.");
  let salon;
  try { salon = app.findRecordById("salons", salonId); } catch (_) { fail("Ce salon n'existe plus."); }
  const owner = text(salon.get("owner"));
  if (!approved(app, owner)) fail("Ce salon n'accepte pas de demandes pour le moment.");
  if (owner === authId) fail("Vous ne pouvez pas envoyer de demande à votre propre salon.");
  return salon;
}

function checkContact(record) {
  const name = text(record.get("customerName"));
  const phone = text(record.get("customerPhone"));
  if (name.length < 2) fail("Indiquez votre nom.");
  if (phone.replace(/[^0-9]/g, "").length < 9) fail("Indiquez un numéro de téléphone valable.");
  record.set("customerName", name);
  record.set("customerPhone", phone);
  record.set("notes", text(record.get("notes")));
}

function checkPending(app, collection, authId, salonId) {
  const pending = app.countRecords(collection, $dbx.hashExp({ customer: authId, salon: salonId, status: "PENDING" }));
  if (pending >= MAX_PENDING_PER_SALON) {
    fail("Vous avez déjà " + MAX_PENDING_PER_SALON + " demandes en attente pour ce salon.");
  }
}

/** Aujourd'hui en Algérie (UTC+1, sans heure d'été), « AAAA-MM-JJ ». */
function algeriaDay(offsetDays) {
  return new Date(Date.now() + 3600000 + offsetDays * 86400000).toISOString().slice(0, 10);
}

function prepareBooking(app, record, authId) {
  const salon = targetSalon(app, record, authId);
  if (text(salon.get("kind")) !== "PROFESSIONAL") fail("Cette boutique ne prend pas de rendez-vous.");
  if (!salon.getBool("bookingOpen")) fail("Ce salon ne prend pas de réservations en ce moment.");
  const owner = text(salon.get("owner"));

  const key = text(record.get("serviceKey"));
  if (!KEY.test(key)) fail("Prestation inconnue.");
  let service;
  try {
    service = app.findFirstRecordByFilter("salonServices", "owner = {:o} && localKey = {:k}", { o: owner, k: key });
  } catch (_) {
    fail("Cette prestation n'existe plus.");
  }
  if (!service.getBool("available")) fail("Cette prestation n'est pas disponible en ce moment.");

  const day = text(record.get("day"));
  if (day < algeriaDay(0) || day > algeriaDay(BOOKING_DAYS_AHEAD)) {
    fail("Choisissez une date entre aujourd'hui et les " + BOOKING_DAYS_AHEAD + " prochains jours.");
  }
  // Créneau libre : horaires et jours du salon, place disponible, pas déjà passé (creneaux.js).
  const busy = require(`${__hooks}/creneaux.js`).checkBookingTime(
    app, salon, day, text(record.get("time")), service.getInt("durationMinutes"));
  if (busy) fail(busy);
  checkContact(record);
  checkPending(app, "salonBookings", authId, salon.id);

  record.set("customer", authId);
  record.set("owner", owner);
  record.set("salonName", text(salon.get("name")));
  record.set("serviceName", text(service.get("nameFr")));
  record.set("durationMinutes", service.getInt("durationMinutes"));
  record.set("priceDzd", service.getInt("priceDzd"));
  // Confirmation automatique quand le salon l'a choisie : le créneau vient d'être vérifié libre.
  record.set("status", salon.getBool("autoConfirm") ? "CONFIRMED" : "PENDING");
}

function readItems(record) {
  let raw = record.get("items");
  let items;
  try {
    items = typeof raw === "string" ? JSON.parse(raw) : JSON.parse(toString(raw));
  } catch (_) {
    fail("Panier illisible.");
  }
  if (!Array.isArray(items) || items.length === 0) fail("Le panier est vide.");
  if (items.length > MAX_LINES) fail("Pas plus de " + MAX_LINES + " produits différents par commande.");
  return items;
}

function prepareOrder(app, record, authId) {
  const salon = targetSalon(app, record, authId);
  const owner = text(salon.get("owner"));
  const seen = {};
  const lines = [];
  let total = 0;
  for (const item of readItems(record)) {
    const key = text(item && item.key);
    const qty = Number(item && item.qty);
    if (!KEY.test(key)) fail("Produit inconnu.");
    if (seen[key]) fail("Un produit apparaît deux fois dans le panier.");
    seen[key] = true;
    if (!Number.isInteger(qty) || qty < 1 || qty > MAX_QTY) fail("Quantité entre 1 et " + MAX_QTY + ".");
    let product;
    try {
      product = app.findFirstRecordByFilter("salonProducts", "owner = {:o} && localKey = {:k}", { o: owner, k: key });
    } catch (_) {
      fail("Un produit n'est plus vendu par cette boutique.");
    }
    if (!product.getBool("inStock")) fail("« " + text(product.get("nameFr")) + " » est en rupture de stock.");
    const price = product.getInt("salePriceDzd");
    total += price * qty;
    lines.push({ key, name: text(product.get("nameFr")), nameAr: text(product.get("nameAr")), priceDzd: price, qty });
  }

  const mode = text(record.get("deliveryMode"));
  if (mode === "LIVRAISON") {
    const wilaya = record.getInt("wilayaCode");
    if (wilaya < 1 || wilaya > 69) fail("Choisissez la wilaya de livraison.");
    if (text(record.get("address")).length < 5) fail("Indiquez l'adresse de livraison.");
    record.set("address", text(record.get("address")));
    record.set("commune", text(record.get("commune")));
  } else if (mode === "RETRAIT") {
    record.set("address", "");
  } else {
    fail("Choisissez le retrait en boutique ou la livraison.");
  }
  checkContact(record);
  checkPending(app, "salonOrders", authId, salon.id);

  record.set("customer", authId);
  record.set("owner", owner);
  record.set("salonName", text(salon.get("name")));
  record.set("items", lines);
  record.set("totalDzd", total);
  record.set("payment", "CASH");
  record.set("status", "PENDING");
}

// Changements de statut permis : [ancien statut] -> statuts possibles, selon qui demande.
const MOVES = {
  salonBookings: {
    customer: { PENDING: ["CANCELLED"], CONFIRMED: ["CANCELLED"] },
    // DONE : la cliente est venue (vaut un tampon de fidélité si le salon a activé sa carte).
    owner: { PENDING: ["CONFIRMED", "DECLINED"], CONFIRMED: ["DONE", "CANCELLED"] },
  },
  salonOrders: {
    customer: { PENDING: ["CANCELLED"] },
    owner: { PENDING: ["CONFIRMED", "DECLINED"], CONFIRMED: ["DELIVERED", "CANCELLED"] },
  },
};

const FIELDS = {
  salonBookings: ["customer", "owner", "salon", "salonName", "customerName", "customerPhone", "notes",
    "serviceKey", "serviceName", "durationMinutes", "priceDzd", "day", "time"],
  salonOrders: ["customer", "owner", "salon", "salonName", "customerName", "customerPhone", "notes",
    "items", "totalDzd", "deliveryMode", "wilayaCode", "commune", "address", "payment"],
};

/** Seul le statut change, et seulement dans le sens permis à celui qui demande. */
function prepareUpdate(collection, record, authId) {
  const original = record.original();
  for (const f of FIELDS[collection]) record.set(f, original.get(f));
  const before = text(original.get("status"));
  const after = text(record.get("status"));
  if (before === after) return;
  const role = text(original.get("owner")) === authId ? "owner"
    : text(original.get("customer")) === authId ? "customer" : null;
  const allowed = role ? (MOVES[collection][role][before] || []) : [];
  if (allowed.indexOf(after) < 0) fail("Ce changement de statut n'est pas permis.");
  if (after === "DONE" && text(original.get("day")) > algeriaDay(0)) {
    fail("Ce rendez-vous n'a pas encore eu lieu : marquez la venue le jour même ou après.");
  }
}

module.exports = { prepareBooking, prepareOrder, prepareUpdate, algeriaDay };
