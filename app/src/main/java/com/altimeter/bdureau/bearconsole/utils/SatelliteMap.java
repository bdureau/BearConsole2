package com.altimeter.bdureau.bearconsole.utils;

/*
 * ============================================================================
 * Project: BearConsole - Model Rocketry Altimeter Management System
 * Class: SatelliteMap
 * Author: Boris du Reau (boris.dureau@neuf.fr)
 *
 * @description:
 *  Satellite / aerial view of the OpenStreetMap (osmdroid) screens: rocket recovery, GPS
 *  status, flight trajectory, and ground of the 3D flight view.
 *   - OpenStreetMap has no imagery: the satellite view uses two tile servers, chosen tile by
 *     tile from the position of the tile centre:
 *       * in France (metropolitan France, Corsica and the overseas departments): the aerial
 *         photographs of the IGN (Geoplateforme, layer ORTHOIMAGERY.ORTHOPHOTOS, Licence
 *         Ouverte, no key), the most detailed and up to date there;
 *       * elsewhere: Esri World Imagery.
 *     A field near a border therefore shows each side with its best source. The outline of
 *     France is simplified: a tile whose centre is outside it uses Esri, which covers the
 *     whole world. At small scales (zoom < 8) Esri is used everywhere.
 *   - The choice "map / satellite" is stored on the phone and shared by all the screens;
 *     a button on each map switches it (setup()).
 *   - The attribution required by the sources (OpenStreetMap contributors, or IGN and Esri)
 *     is displayed on the map (osmdroid CopyrightOverlay).
 *  The satellite tiles are downloaded when they are displayed and kept in the osmdroid
 *  cache: to use them on a field without network, display the field beforehand.
 * ============================================================================
 */

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.altimeter.bdureau.bearconsole.R;

import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.Overlay;

public final class SatelliteMap {

    private static final String PREFS = "BearConsoleMap";
    private static final String KEY_SATELLITE = "OpenMapSatellite";

    /** Satellite tiles: IGN in France, Esri elsewhere. */
    public static final ITileSource SATELLITE = new IgnEsriTileSource();

    private SatelliteMap() {
    }

    /** True if the user chose the satellite view (false by default: map). */
    public static boolean isSatellite(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_SATELLITE, false);
    }

    public static void setSatellite(@NonNull Context context, boolean satellite) {
        prefs(context).edit().putBoolean(KEY_SATELLITE, satellite).apply();
    }

    /** Tile source of the view chosen by the user (also used by the 3D flight view). */
    @NonNull
    public static ITileSource tileSource(@NonNull Context context) {
        return isSatellite(context) ? SATELLITE : TileSourceFactory.MAPNIK;
    }

    /**
     * Prepares a map: tile source of the stored choice, attribution of the sources, and the
     * button that switches between the map and the satellite view (it shows the view it
     * switches to).
     *
     * @param toggle "map / satellite" button of the screen, or null
     */
    public static void setup(@NonNull MapView map, @Nullable Button toggle) {
        Context context = map.getContext();
        map.setTileSource(tileSource(context));
        addAttribution(map);
        if (toggle == null) return;
        updateToggle(toggle, isSatellite(context));
        toggle.setOnClickListener(v -> {
            boolean satellite = !isSatellite(context);
            setSatellite(context, satellite);
            map.setTileSource(tileSource(context));
            updateToggle(toggle, satellite);
            map.invalidate();
        });
    }

    /**
     * Adds the attribution of the tile source to the map (text of the current source, kept
     * up to date by osmdroid when the source changes). Call it again after clearing the
     * overlays of the map.
     */
    public static void addAttribution(@NonNull MapView map) {
        for (Overlay o : map.getOverlays()) {
            if (o instanceof CopyrightOverlay) return;
        }
        map.getOverlays().add(new CopyrightOverlay(map.getContext()));
    }

    private static void updateToggle(Button toggle, boolean satellite) {
        toggle.setText(satellite ? R.string.map_view_plan : R.string.map_view_satellite);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------------------------------
    // Tile source
    // ------------------------------------------------------------------------------------

    /** Below this zoom level the whole view uses Esri (one source for a whole region). */
    private static final int IGN_MIN_ZOOM = 8;

    private static final String IGN_URL = "https://data.geopf.fr/wmts?SERVICE=WMTS&REQUEST=GetTile"
            + "&VERSION=1.0.0&LAYER=ORTHOIMAGERY.ORTHOPHOTOS&STYLE=normal&TILEMATRIXSET=PM"
            + "&FORMAT=image/jpeg&TILEMATRIX=%d&TILEROW=%d&TILECOL=%d";
    private static final String ESRI_URL =
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/%d/%d/%d";

    /**
     * Simplified outline of metropolitan France (longitude, latitude), along the coast and
     * slightly inside the land borders (the neighbours are better served by Esri).
     */
    private static final double[][] FRANCE = {
            {-1.78, 43.36}, {-1.30, 44.40}, {-1.25, 45.60}, {-1.60, 46.20}, {-2.25, 46.90},
            {-2.60, 47.30}, {-4.40, 47.70}, {-4.85, 48.05}, {-4.85, 48.60}, {-3.90, 48.80},
            {-3.00, 48.90}, {-2.00, 48.70}, {-1.60, 48.65}, {-1.95, 49.15}, {-1.95, 49.75},
            {-1.20, 49.75}, {-0.20, 49.35}, {0.05, 49.55}, {1.40, 50.10}, {1.55, 50.95},
            {2.55, 51.10}, {3.30, 50.75}, {4.15, 50.25}, {4.85, 50.10}, {5.40, 49.60},
            {6.35, 49.45}, {7.95, 49.00}, {7.55, 47.60}, {6.95, 47.40}, {6.10, 46.45},
            {6.10, 46.20}, {6.95, 45.90}, {7.05, 45.25}, {6.65, 44.95}, {6.95, 44.40},
            {7.45, 43.80}, {7.40, 43.70}, {6.20, 43.00}, {5.00, 43.30}, {4.00, 43.45},
            {3.25, 43.05}, {3.10, 42.45}, {1.75, 42.50}, {0.70, 42.85}, {-0.70, 42.85},
            {-1.40, 43.05}
    };

    /** Corsica and the overseas departments: {west, south, east, north}. */
    private static final double[][] FRENCH_BOXES = {
            {8.50, 41.33, 9.60, 43.05},      // Corse
            {-61.85, 15.80, -60.95, 16.55},  // Guadeloupe
            {-61.25, 14.38, -60.80, 14.90},  // Martinique
            {-54.60, 2.10, -51.60, 5.80},    // Guyane
            {55.20, -21.40, 55.85, -20.85},  // La Reunion
            {45.00, -13.00, 45.30, -12.60}   // Mayotte
    };

    /** True if the point is in France (simplified outline). */
    static boolean inFrance(double lat, double lon) {
        for (double[] b : FRENCH_BOXES) {
            if (lon >= b[0] && lat >= b[1] && lon <= b[2] && lat <= b[3]) return true;
        }
        // Ray casting in the outline of metropolitan France
        boolean inside = false;
        for (int i = 0, j = FRANCE.length - 1; i < FRANCE.length; j = i++) {
            double xi = FRANCE[i][0], yi = FRANCE[i][1], xj = FRANCE[j][0], yj = FRANCE[j][1];
            if ((yi > lat) != (yj > lat) && lon < (xj - xi) * (lat - yi) / (yj - yi) + xi) {
                inside = !inside;
            }
        }
        return inside;
    }

    /**
     * Web Mercator tiles (same numbering for both servers, the IGN "PM" matrix set is the
     * Google / OSM grid): the URL is chosen from the position of the centre of the tile.
     */
    private static final class IgnEsriTileSource extends OnlineTileSourceBase {

        IgnEsriTileSource() {
            super("SatelliteIgnEsri", 0, 19, 256, ".jpg", new String[]{ESRI_URL},
                    "Satellite: © IGN (France), Esri, Vantor, Earthstar Geographics",
                    // 2 downloads at a time, no bulk download (fair use of the servers)
                    new TileSourcePolicy(2, TileSourcePolicy.FLAG_NO_BULK));
        }

        @Override
        public String getTileURLString(long pMapTileIndex) {
            int z = MapTileIndex.getZoom(pMapTileIndex);
            int x = MapTileIndex.getX(pMapTileIndex);
            int y = MapTileIndex.getY(pMapTileIndex);
            if (z >= IGN_MIN_ZOOM) {
                double n = Math.pow(2.0, z);
                double lon = (x + 0.5) / n * 360.0 - 180.0;
                double lat = Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1 - 2 * (y + 0.5) / n))));
                if (inFrance(lat, lon)) {
                    return String.format(java.util.Locale.US, IGN_URL, z, y, x);
                }
            }
            return String.format(java.util.Locale.US, ESRI_URL, z, y, x);
        }
    }
}
