import { useEffect, useRef } from "react";
import { MapContainer, TileLayer, Marker, Popup, useMap } from "react-leaflet";
import L from "leaflet";
import "leaflet/dist/leaflet.css";
// Adds rotation support to Leaflet (patches L.Map). Maps still default to north-up; users can rotate.
import "leaflet-rotate";

// A clean, professional custom pin (indigo teardrop + white centre + soft shadow) instead of Leaflet's
// default blue marker. Using an inline-SVG divIcon also sidesteps the bundler marker-image path issue.
const pinIcon = L.divIcon({
  className: "", // drop Leaflet's default white box so only our SVG shows
  html: `
    <svg width="30" height="40" viewBox="0 0 30 40" xmlns="http://www.w3.org/2000/svg" style="filter: drop-shadow(0 2px 3px rgba(15,23,42,0.35));">
      <path d="M15 0C6.716 0 0 6.716 0 15c0 10.5 15 25 15 25s15-14.5 15-25C30 6.716 23.284 0 15 0Z" fill="#4f46e5"/>
      <circle cx="15" cy="15" r="5.5" fill="#ffffff"/>
    </svg>`,
  iconSize: [30, 40],
  iconAnchor: [15, 40],
  popupAnchor: [0, -38],
});

// The client's own position ("you are here") — same teardrop shape in red so it reads clearly apart
// from the indigo business pins.
const userPinIcon = L.divIcon({
  className: "",
  html: `
    <svg width="30" height="40" viewBox="0 0 30 40" xmlns="http://www.w3.org/2000/svg" style="filter: drop-shadow(0 2px 3px rgba(15,23,42,0.35));">
      <path d="M15 0C6.716 0 0 6.716 0 15c0 10.5 15 25 15 25s15-14.5 15-25C30 6.716 23.284 0 15 0Z" fill="#dc2626"/>
      <circle cx="15" cy="15" r="5.5" fill="#ffffff"/>
    </svg>`,
  iconSize: [30, 40],
  iconAnchor: [15, 40],
  popupAnchor: [0, -38],
});

// Collect the map's points-of-interest (businesses + the optional user location) as [lat, lng] pairs.
const coordsOf = (points, userLocation) => {
  const coords = points.map((p) => [p.latitude, p.longitude]);
  if (userLocation) coords.push([userLocation.latitude, userLocation.longitude]);
  return coords;
};

// With 2+ points, zoom/pan the map so they all fit; a single point keeps the fixed center + zoom.
function FitBounds({ points, userLocation, defaultZoom }) {
  const map = useMap();
  useEffect(() => {
    const coords = coordsOf(points, userLocation);
    if (coords.length > 1) {
      map.fitBounds(L.latLngBounds(coords), { padding: [40, 40] });
    } else if (coords.length === 1) {
      map.setView(coords[0], defaultZoom);
    }
  }, [points, userLocation, defaultZoom, map]);
  return null;
}

// A single "reset view" button: returns the map to north AND re-frames the original location(s)
// (businesses + the user pin), after the user has panned / zoomed / rotated away.
function ResetViewButton({ points, userLocation, defaultZoom }) {
  const map = useMap();
  const ref = useRef(null);

  // Stop clicks/scroll on the button from reaching (and dragging/zooming) the map underneath.
  useEffect(() => {
    if (ref.current) {
      L.DomEvent.disableClickPropagation(ref.current);
      L.DomEvent.disableScrollPropagation(ref.current);
    }
  }, []);

  const resetView = () => {
    if (map.setBearing) map.setBearing(0); // back to north (leaflet-rotate)
    const coords = coordsOf(points, userLocation);
    if (coords.length > 1) {
      map.fitBounds(L.latLngBounds(coords), { padding: [40, 40] });
    } else if (coords.length === 1) {
      map.setView(coords[0], defaultZoom);
    }
  };

  return (
    <button
      ref={ref}
      type="button"
      onClick={resetView}
      aria-label="Reset map view"
      title="Reset map view"
      className="absolute top-3 left-3 z-[1000] flex h-9 w-9 items-center justify-center rounded-lg border border-slate-300 bg-white/95 text-slate-700 shadow-md transition-colors hover:bg-white"
    >
      <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <circle cx="12" cy="12" r="3" />
        <path d="M12 2v3M12 19v3M2 12h3M19 12h3" />
      </svg>
    </button>
  );
}

/**
 * A read-only OpenStreetMap map (free, no API key) with one or more business pins, plus an optional red
 * "you are here" pin from `userLocation` ({ latitude, longitude, label }). Renders nothing when there's
 * nothing to show. `onSelect(point)` makes each business pin's popup name a clickable link (used on the
 * search page). Zoom is via scroll-wheel / pinch — the +/- control is hidden. The `relative z-0` wrapper
 * keeps Leaflet's internal high z-index panes from escaping over other page content.
 */
export default function BusinessMap({
  points,
  userLocation = null,
  heightClass = "h-96",
  scrollZoom = true,
  defaultZoom = 15,
  onSelect,
}) {
  const located = points.filter((p) => p.latitude != null && p.longitude != null);
  const hasUser = userLocation && userLocation.latitude != null && userLocation.longitude != null;
  if (located.length === 0 && !hasUser) return null;
  const center = hasUser
    ? [userLocation.latitude, userLocation.longitude]
    : [located[0].latitude, located[0].longitude];

  return (
    <MapContainer
      center={center}
      zoom={defaultZoom}
      scrollWheelZoom={scrollZoom}
      zoomControl={false}
      rotate={true}
      bearing={0}
      touchRotate={true}
      shiftKeyRotate={true}
      rotateControl={false}
      className={`relative z-0 w-full rounded-2xl border border-blue-200/60 ${heightClass}`}
    >
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      {located.map((p, i) => (
        <Marker key={p.id ?? i} position={[p.latitude, p.longitude]} icon={pinIcon}>
          {p.label && (
            <Popup>
              {onSelect ? (
                <button
                  type="button"
                  onClick={() => onSelect(p)}
                  className="font-semibold text-blue-600 hover:underline"
                >
                  {p.label}
                </button>
              ) : (
                p.label
              )}
            </Popup>
          )}
        </Marker>
      ))}
      {hasUser && (
        <Marker position={[userLocation.latitude, userLocation.longitude]} icon={userPinIcon}>
          {userLocation.label && <Popup>{userLocation.label}</Popup>}
        </Marker>
      )}
      <FitBounds points={located} userLocation={hasUser ? userLocation : null} defaultZoom={defaultZoom} />
      <ResetViewButton points={located} userLocation={hasUser ? userLocation : null} defaultZoom={defaultZoom} />
    </MapContainer>
  );
}
