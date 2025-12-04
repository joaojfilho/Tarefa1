package com.example.posicionamentoglobal_gps;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebView;
import android.widget.Toast;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "GPS_APP";
    private static final int PERMISSIONS_REQUEST_CODE = 100;
    private LocationManager locationManager;
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Log.d(TAG, "onCreate: Activity criada");

        // Inicializar WebView
        webView = findViewById(R.id.webv);
        if (webView != null) {
            Log.d(TAG, "onCreate: WebView encontrado");
            webView.getSettings().setJavaScriptEnabled(true);
        } else {
            Log.e(TAG, "onCreate: WebView NÃO encontrado!");
            Toast.makeText(this, "Erro: WebView não carregado", Toast.LENGTH_SHORT).show();
        }
    }

    public void buscarInformacoesGPS(View v) {
        Log.d(TAG, "buscarInformacoesGPS: Botão clicado");

        // Primeiro, verificar se o WebView foi encontrado
        if (webView == null) {
            webView = findViewById(R.id.webv);
            if (webView == null) {
                Toast.makeText(this, "ERRO: WebView não encontrado!", Toast.LENGTH_LONG).show();
                Log.e(TAG, "WebView com ID 'webv' não encontrado no layout");
                return;
            }
            webView.getSettings().setJavaScriptEnabled(true);
        }

        // Verificar permissões
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Solicitando permissões...");

            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    PERMISSIONS_REQUEST_CODE);
        } else {
            Log.d(TAG, "Permissões já concedidas, obtendo localização...");
            obterLocalizacao();
        }
    }

    private void obterLocalizacao() {
        Log.d(TAG, "obterLocalizacao: Iniciando...");

        try {
            locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

            if (locationManager == null) {
                Log.e(TAG, "LocationManager é null!");
                Toast.makeText(this, "Serviço de localização não disponível", Toast.LENGTH_SHORT).show();
                return;
            }

            // Verificar se o provider está habilitado
            boolean isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
            boolean isGPSEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);

            if (!isNetworkEnabled && !isGPSEnabled) {
                Log.w(TAG, "Nenhum provider de localização habilitado");
                Toast.makeText(this, "Por favor, habilite a localização", Toast.LENGTH_LONG).show();
                return;
            }

            // Criar listener
            LocationListener locationListener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    Log.d(TAG, "onLocationChanged: Localização recebida!");
                    double latitude = location.getLatitude();
                    double longitude = location.getLongitude();

                    String msg = "Lat: " + latitude + ", Long: " + longitude;
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();

                    mostrarMapa(latitude, longitude);

                    // Parar atualizações após obter uma localização
                    try {
                        locationManager.removeUpdates(this);
                    } catch (SecurityException e) {
                        Log.e(TAG, "Erro ao remover updates: " + e.getMessage());
                    }
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {
                    Log.d(TAG, "onStatusChanged: " + provider + " status: " + status);
                }

                @Override
                public void onProviderEnabled(String provider) {
                    Log.d(TAG, "onProviderEnabled: " + provider);
                }

                @Override
                public void onProviderDisabled(String provider) {
                    Log.d(TAG, "onProviderDisabled: " + provider);
                }
            };

            // Solicitar atualizações de localização
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {

                Log.d(TAG, "Solicitando atualizações de localização...");

                // Tentar GPS primeiro, depois NETWORK
                if (isGPSEnabled) {
                    locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            1000, // 1 segundo
                            1,    // 1 metro
                            locationListener);
                    Log.d(TAG, "Usando GPS_PROVIDER");
                }

                if (isNetworkEnabled) {
                    locationManager.requestLocationUpdates(
                            LocationManager.NETWORK_PROVIDER,
                            1000,
                            1,
                            locationListener);
                    Log.d(TAG, "Usando NETWORK_PROVIDER");
                }

                // Também obter última localização conhecida
                Location lastLocation = null;
                if (isGPSEnabled) {
                    lastLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                }
                if (lastLocation == null && isNetworkEnabled) {
                    lastLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }

                if (lastLocation != null) {
                    Log.d(TAG, "Usando última localização conhecida");
                    double latitude = lastLocation.getLatitude();
                    double longitude = lastLocation.getLongitude();

                    String msg = "Última localização: Lat: " + latitude + ", Long: " + longitude;
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();

                    mostrarMapa(latitude, longitude);
                } else {
                    Toast.makeText(this, "Buscando localização...", Toast.LENGTH_SHORT).show();
                    // Usar coordenadas de teste após 2 segundos se não conseguir localização
                    webView.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            mostrarMapa(-22.9068, -43.1729); // Rio de Janeiro para teste
                            Toast.makeText(MainActivity.this, "Usando coordenadas de teste", Toast.LENGTH_SHORT).show();
                        }
                    }, 2000);
                }
            }

        } catch (SecurityException e) {
            Log.e(TAG, "Erro de segurança: " + e.getMessage());
            Toast.makeText(this, "Erro de permissão", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Erro: " + e.getMessage(), e);
            Toast.makeText(this, "Erro: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        Log.d(TAG, "onRequestPermissionsResult: Código=" + requestCode);

        if (requestCode == PERMISSIONS_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Permissão concedida!");
                Toast.makeText(this, "Permissão concedida, buscando localização...", Toast.LENGTH_SHORT).show();
                obterLocalizacao();
            } else {
                Log.d(TAG, "Permissão negada");
                Toast.makeText(this, "Permissão negada. O app precisa de localização.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void mostrarMapa(final double latitude, final double longitude) {
        Log.d(TAG, "mostrarMapa: Lat=" + latitude + ", Long=" + longitude);

        // Usar coordenadas fixas para teste se necessário
        double lat = latitude;
        double lon = longitude;

        if (lat == 0 && lon == 0) {
            // Coordenadas do Rio de Janeiro para teste
            lat = -22.9068;
            lon = -43.1729;
            Log.d(TAG, "Usando coordenadas de teste");
        }

        final String url = "https://maps.google.com/maps?q=" + lat + "," + lon + "&z=15";
        Log.d(TAG, "Carregando URL: " + url);

        // Executar na thread UI
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    webView.loadUrl(url);
                    Toast.makeText(MainActivity.this, "Carregando mapa...", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Log.e(TAG, "Erro ao carregar WebView: " + e.getMessage());
                    Toast.makeText(MainActivity.this, "Erro ao carregar mapa", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    // Método para teste rápido com coordenadas fixas
    public void testarComCoordenadasFixas(View v) {
        Log.d(TAG, "testarComCoordenadasFixas: Usando coordenadas fixas");
        mostrarMapa(-22.9068, -43.1729); // Rio de Janeiro
    }
}