// BEAUTIZY — carte de fidélité (chargé par fidelite.pb.js et reservations_commandes.pb.js).
//
// Un tampon par rendez-vous marqué « venue effectuée » (DONE) ou par commande remise (DELIVERED),
// seulement si le salon a activé sa carte. C'est le serveur qui tamponne : ni la cliente ni le
// pro ne peuvent changer le nombre de tampons depuis l'appli.

const MIN_STAMPS = 3;
const MAX_STAMPS = 20;

function fail(message) {
  throw new BadRequestError(message);
}

function text(v) {
  if (v === null || v === undefined) return "";
  return String(v).trim();
}

/** Réglages envoyés par le pro pour son salon : vérifiés et nettoyés. */
function checkSettings(record) {
  record.set("loyaltyReward", text(record.get("loyaltyReward")));
  if (!record.getBool("loyaltyOn")) return;
  const goal = record.getInt("loyaltyStamps");
  if (goal < MIN_STAMPS || goal > MAX_STAMPS) {
    fail("Choisissez entre " + MIN_STAMPS + " et " + MAX_STAMPS + " passages pour la carte de fidélité.");
  }
  if (text(record.get("loyaltyReward")).length < 2) fail("Indiquez la récompense de la carte de fidélité.");
}

/** Vrai quand ce changement de statut (déjà accepté) vaut un tampon. */
function stampDue(collection, before, after) {
  if (before === after) return false;
  if (collection === "salonBookings") return before === "CONFIRMED" && after === "DONE";
  if (collection === "salonOrders") return before === "CONFIRMED" && after === "DELIVERED";
  return false;
}

/** Nouveaux compteurs après un tampon : [tampons, récompenses gagnées en plus]. */
function nextStamps(stamps, goal) {
  const total = stamps + 1;
  return [total % goal, Math.floor(total / goal)];
}

/** Ajoute un tampon sur la carte de la cliente pour ce salon (crée la carte au premier passage). */
function addStamp(app, request) {
  let salon;
  try { salon = app.findRecordById("salons", text(request.get("salon"))); } catch (_) { return false; }
  if (!salon.getBool("loyaltyOn")) return false;
  const goal = salon.getInt("loyaltyStamps");
  if (goal < MIN_STAMPS || goal > MAX_STAMPS) return false;
  const customer = text(request.get("customer"));
  let card;
  try {
    card = app.findFirstRecordByFilter("loyaltyCards", "customer = {:c} && salon = {:s}", { c: customer, s: salon.id });
  } catch (_) {
    card = new Record(app.findCollectionByNameOrId("loyaltyCards"));
    card.set("customer", customer);
    card.set("salon", salon.id);
  }
  const [stamps, won] = nextStamps(Math.min(card.getInt("stamps"), goal - 1), goal);
  card.set("owner", text(salon.get("owner")));
  card.set("salonName", text(salon.get("name")));
  card.set("customerName", text(request.get("customerName")));
  card.set("goal", goal);
  card.set("reward", text(salon.get("loyaltyReward")));
  card.set("stamps", stamps);
  card.set("rewardsReady", card.getInt("rewardsReady") + won);
  card.set("totalStamps", card.getInt("totalStamps") + 1);
  card.set("lastStampAt", new DateTime());
  app.save(card);
  return true;
}

/** Le pro ne peut que marquer une récompense comme utilisée : rewardsUsed + 1, rewardsReady - 1. */
function prepareRedeem(record) {
  const original = record.original();
  const used = record.getInt("rewardsUsed");
  for (const f of ["customer", "owner", "salon", "salonName", "customerName", "stamps", "goal", "reward",
    "rewardsReady", "rewardsUsed", "totalStamps", "lastStampAt"]) {
    record.set(f, original.get(f));
  }
  if (used === original.getInt("rewardsUsed")) return;
  if (used !== original.getInt("rewardsUsed") + 1) fail("Cette récompense a déjà été utilisée. Actualisez la liste.");
  if (original.getInt("rewardsReady") < 1) fail("Cette cliente n'a pas de récompense à utiliser.");
  record.set("rewardsReady", original.getInt("rewardsReady") - 1);
  record.set("rewardsUsed", used);
}

module.exports = { checkSettings, stampDue, nextStamps, addStamp, prepareRedeem, MIN_STAMPS, MAX_STAMPS };
