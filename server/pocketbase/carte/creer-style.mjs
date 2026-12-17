// Builds the street-map style of BEAUTIZY's test server: OpenStreetMap data (Protomaps build),
// light colours of BEAUTIZY, no shops or restaurants (only beauty salons are drawn, by the app).
// Tiles, fonts and icons are all read from the owner's server: "__SERVEUR__" is replaced by its
// address in the app. Run from a folder where @protomaps/basemaps is installed:
//   node creer-style.mjs <output style.json>
import { writeFileSync } from "node:fs";
import { layers, namedFlavor } from "@protomaps/basemaps";

const out = process.argv[2];
if (!out) {
  console.error("usage: node creer-style.mjs <style.json>");
  process.exit(2);
}

// BEAUTIZY: warm cream land, soft water and greens, so the gold salon pins stand out.
const flavor = {
  ...namedFlavor("light"),
  background: "#EAE3D6",
  earth: "#F7F2EA",
  sand: "#F1EADC",
  beach: "#F3EBD8",
  park_a: "#E1EAD9",
  park_b: "#CFE0C6",
  wood_a: "#E0E8D6",
  wood_b: "#CADDBF",
  scrub_a: "#E6EBDC",
  scrub_b: "#D5E2C9",
  water: "#BFDCE6",
  buildings: "#E8DFD2",
  pedestrian: "#F2EDE4",
  hospital: "#F1E6E3",
  school: "#F1EADF",
  industrial: "#E9E6E1",
  roads_label_minor: "#6F6556",
  roads_label_minor_halo: "#FFFFFF",
  roads_label_major: "#5A5043",
  roads_label_major_halo: "#FFFFFF",
  city_label: "#4A3F33",
  city_label_halo: "#FFFFFF",
  subplace_label: "#7A6E60",
  subplace_label_halo: "#FFFFFF",
};

const all = layers("protomaps", flavor, { lang: "fr" });
const kept = all.filter((l) => l["source-layer"] !== "pois");

// Street names a little larger, for a phone held at arm's length.
for (const layer of kept) {
  if (layer.type === "symbol" && layer["source-layer"] === "roads" && layer.layout?.["text-size"] !== undefined) {
    const size = layer.layout["text-size"];
    if (typeof size === "number") layer.layout["text-size"] = size + 1;
  }
}

const style = {
  version: 8,
  name: "BEAUTIZY - plan de l'Algerie",
  sources: {
    protomaps: {
      type: "vector",
      url: "pmtiles://__SERVEUR__/carte/algerie.pmtiles",
      attribution: "© Protomaps © OpenStreetMap",
    },
  },
  glyphs: "__SERVEUR__/carte/fonts/{fontstack}/{range}.pbf",
  sprite: "__SERVEUR__/carte/sprites/light",
  layers: kept,
};

const fonts = new Set();
const collect = (v) => {
  if (Array.isArray(v)) {
    if (v.length && v.every((x) => typeof x === "string") && v.some((x) => x.startsWith("Noto"))) v.forEach((x) => fonts.add(x));
    else v.forEach(collect);
  }
};
kept.forEach((l) => collect(l.layout?.["text-font"]));

writeFileSync(out, JSON.stringify(style));
console.log(`style: ${kept.length} layers (${all.length - kept.length} removed), fonts: ${[...fonts].join(", ")}`);
