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

// With 2+ pins, zoom/pan the map so they all fit; a single pin keeps the fixed center + zoom.
function FitBounds({ points }) {
  const map = useMap();
  useEffect(() => {
    if (points.length > 1) {
      const bounds = L.latLngBounds(points.map((p) => [p.latitude, p.longitude]));
      map.fitBounds(bounds, { padding: [40, 40] });
    }
  }, [points, map]);
  return null;
}

// A single "reset view" button: returns the map to north AND re-frames the original business
// location(s), after the user has panned / zoomed / rotated away.
function ResetViewButton({ points, defaultZoom }) {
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
    if (points.length > 1) {
      map.fitBounds(L.latLngBounds(points.map((p) => [p.latitude, p.longitude])), { padding: [40, 40] });
    } else if (points.length === 1) {
      map.setView([points[0].latitude, points[0].longitude], defaultZoom);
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
 * A read-only OpenStreetMap map (free, no API key) with one or more business pins. Renders nothing when
 * no point has coordinates. `onSelect(point)` makes each pin's popup name a clickable link (used on the
 * search page to open a business). Zoom is via scroll-wheel / pinch — the +/- control is hidden. The
 * `relative z-0` wrapper keeps Leaflet's internal high z-index panes from escaping over other page content.
 */
export default function BusinessMap({
  points,
  heightClass = "h-96",
  scrollZoom = true,
  defaultZoom = 15,
  onSelect,
}) {
  const located = points.filter((p) => p.latitude != null && p.longitude != null);
  if (located.length === 0) return null;
  const center = [located[0].latitude, located[0].longitude];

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
      <FitBounds points={located} />
      <ResetViewButton points={located} defaultZoom={defaultZoom} />
    </MapContainer>
  );
}
