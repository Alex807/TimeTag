// Romania's 41 counties (județe) + the municipality of București — the closed set used for the
// business "District" field. Plain proper nouns (same in RO and EN), so no translation is needed.
export const ROMANIAN_COUNTIES = [
  "Alba", "Arad", "Argeș", "Bacău", "Bihor", "Bistrița-Năsăud", "Botoșani", "Brașov", "Brăila",
  "București", "Buzău", "Caraș-Severin", "Călărași", "Cluj", "Constanța", "Covasna", "Dâmbovița",
  "Dolj", "Galați", "Giurgiu", "Gorj", "Harghita", "Hunedoara", "Ialomița", "Iași", "Ilfov",
  "Maramureș", "Mehedinți", "Mureș", "Neamț", "Olt", "Prahova", "Satu Mare", "Sălaj", "Sibiu",
  "Suceava", "Teleorman", "Timiș", "Tulcea", "Vaslui", "Vâlcea", "Vrancea",
];

// Counties whose name contains the typed term (case-insensitive) — powers the District typeahead.
export const filterCounties = (term) => {
  const needle = (term || "").trim().toLowerCase();
  if (!needle) return [];
  return ROMANIAN_COUNTIES.filter((c) => c.toLowerCase().includes(needle));
};
