package com.altimeter.bdureau.bearconsole.telemetry.TelemetryStatusFragment;

/**
 * ============================================================================
 * Project: BearConsole - Model Rocketry Altimeter Management System
 * Class: GPSOpenMapStatusFragment
 * Author: Boris du Reau (boris.dureau@neuf.fr)
 *
 * @description:
 *  AltiGPS map tab (OpenStreetMap / osmdroid) of the telemetry and status screens: positions of
 *  the rocket and of the phone, and the line between them.
 * ============================================================================
 */

import androidx.annotation.NonNull;
import android.content.Context;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.viewpager.widget.ViewPager;

import com.altimeter.bdureau.bearconsole.ConsoleApplication;
import com.altimeter.bdureau.bearconsole.R;
import com.altimeter.bdureau.bearconsole.utils.SatelliteMap;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;

public class GPSOpenMapStatusFragment extends Fragment {
    private static final String TAG = "Tab3StatusFragment";
    private boolean ViewCreated = false;

    private MapView mMap= null;
    private ConsoleApplication myBT;
    private ViewPager lPager;
    private Button butBack, butShareMap;

    private Marker marker,markerDest;
    private Polyline polyline= null;
    private IMapController mapController  = null;

    /** Required by the framework to re-create the fragment (configuration change, process restore). */
    public GPSOpenMapStatusFragment() {
        super();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        // After a re-creation by the framework the dependencies were not given by a
        // constructor: the application object is always available from the context
        if (myBT == null) {
            myBT = (ConsoleApplication) context.getApplicationContext();
        }
    }

    /**
     * ViewPager of the host activity, used to go back to the first tab. After a re-creation
     * it was not given by the constructor and is looked up in the activity layout.
     */
    private ViewPager getPager() {
        if (lPager == null && getActivity() != null) {
            lPager = getActivity().findViewById(R.id.container);
        }
        return lPager;
    }

    public GPSOpenMapStatusFragment(ConsoleApplication bt, ViewPager pager) {
        myBT = bt;
        lPager = pager;
    }


    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Configuration.getInstance().load(this.getContext(),
                PreferenceManager.getDefaultSharedPreferences(this.getContext()));
        View view = inflater.inflate(R.layout.fragment_altimeter_status_open_map, container, false);

        butBack = (Button) view.findViewById(R.id.butBack);
        butShareMap = (Button) view.findViewById(R.id.butShareMap);

        mMap = (MapView) view.findViewById(R.id.mapOpenMapStatus);
        // Map or satellite view (IGN in France, Esri elsewhere), attribution of the sources
        SatelliteMap.setup(mMap, view.findViewById(R.id.butMapType));
        mMap.setBuiltInZoomControls(true);
        mMap.setMultiTouchControls(true);


        marker = new Marker(mMap);
        marker.setIcon(getResources().getDrawable(R.drawable.ic_person_map));
        mMap.getOverlays().add(marker);

        markerDest = new Marker(mMap);
        markerDest.setIcon(getResources().getDrawable(R.drawable.ic_rocket_map));
        mMap.getOverlays().add(markerDest);

        polyline = new Polyline(mMap);
        polyline.setColor(myBT.getAppConf().ConvertColor(myBT.getAppConf().getMapColor()));
        polyline.setWidth(10);
        mMap.getOverlays().add(polyline);

        mapController = mMap.getController();
        mapController.setZoom(15.0);

        butBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (getPager() != null) getPager().setCurrentItem(0);

            }
        });

        butShareMap.setOnClickListener(new View.OnClickListener()
        {
            @Override
            public void onClick(View v)
            {
                takeMapScreenshot(view);
            }
        });

        ViewCreated = true;
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        Configuration.getInstance().load(getView().getContext(),
                PreferenceManager.getDefaultSharedPreferences(getView().getContext()));
        if (mMap != null) {
            mMap.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        Configuration.getInstance().save(getView().getContext(),
                PreferenceManager.getDefaultSharedPreferences(getView().getContext()));
        if (mMap != null) {
            mMap.onPause();
        }
    }
    public void updateLocation(double latitude, double longitude, double rocketLat, double rocketLong) {
        GeoPoint dest = new GeoPoint(rocketLat, rocketLong);
        if(mMap !=null){
            GeoPoint latLng = new GeoPoint(latitude, longitude);
            mapController.setCenter(latLng);
            if(marker != null) {
                marker.setPosition(latLng);
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            }
            if(markerDest != null) {
                markerDest.setPosition(dest);
            }

            if (polyline != null) {
                ArrayList<GeoPoint> pathPoints=new ArrayList();
                pathPoints.add(latLng);
                pathPoints.add(dest);
                try  {
                    polyline.setPoints(pathPoints);
                    //mMap.animate().
                    if(mMap.getZoomLevelDouble() > 10.0) {
                        mapController.setCenter(latLng);
                    } else {
                        mapController.setCenter(latLng);
                        mapController.setZoom(15.0);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private  void takeMapScreenshot(View view) {
        Date date = new Date();
        CharSequence format = DateFormat.format("MM-dd-yyyy_hh:mm:ss", date);

        try {
            File mainDir = new File(
                    this.getContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES), "FileShare");
            if (!mainDir.exists()) {
                boolean mkdir = mainDir.mkdir();
            }

            String path = mainDir + "/" + "AltiMultiCurve" + "-" + format + ".jpeg";
            view.setDrawingCacheEnabled(true);
            Bitmap bitmap = Bitmap.createBitmap(view.getDrawingCache());
            view.setDrawingCacheEnabled(false);


            File imageFile = new File(path);
            FileOutputStream fileOutputStream = new FileOutputStream(imageFile);
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, fileOutputStream);
            fileOutputStream.flush();
            fileOutputStream.close();
            shareScreenShot(imageFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private  void shareScreenShot(File imageFile ) {
        Log.d("Package Name", "Package Name" + this.getContext().getPackageName());
        Uri uri = FileProvider.getUriForFile(
                this.getContext(),
                this.getContext().getPackageName() +  ".provider",
                imageFile);

        Intent intent = new Intent();
        intent.setAction(Intent.ACTION_SEND);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setType("image/*");
        intent.putExtra(android.content.Intent.EXTRA_TEXT, getString(R.string.bear_console_has_shared6));
        intent.putExtra(Intent.EXTRA_STREAM, uri);

        try {
            this.startActivity(Intent.createChooser(intent, getString(R.string.share_with6)));
        } catch (ActivityNotFoundException e) {
        }
    }

}