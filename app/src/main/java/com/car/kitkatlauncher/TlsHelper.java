package com.car.kitkatlauncher;

import android.content.Context;

import org.conscrypt.Conscrypt;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.security.KeyStore;
import java.security.Security;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

import okhttp3.ConnectionPool;
import okhttp3.ConnectionSpec;
import okhttp3.OkHttpClient;

/**
 * Configures TLS 1.2/1.3 (via Conscrypt when available, with Android 4.x fallback)
 * and augments the legacy system trust store with modern public Root CAs.
 */
public final class TlsHelper {

    private static volatile boolean initialized = false;
    private static volatile boolean conscryptLoaded = false;
    private static X509TrustManager compositeTrustManager;
    private static SSLSocketFactory tlsSocketFactory;

    private TlsHelper() {
    }

    public static synchronized void install(Context context) {
        if (initialized) {
            return;
        }
        try {
            Security.insertProviderAt(Conscrypt.newProvider(), 1);
            conscryptLoaded = true;
        } catch (Throwable ignored) {
            conscryptLoaded = false;
        }

        try {
            X509TrustManager systemTm = createDefaultTrustManager(null);
            X509TrustManager extraTm = createExtraRootsTrustManager(context);
            compositeTrustManager = new CompositeX509TrustManager(systemTm, extraTm);

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{compositeTrustManager}, null);

            tlsSocketFactory = new Tls12SocketFactory(sslContext.getSocketFactory());
            SSLContext.setDefault(sslContext);
            HttpsURLConnection.setDefaultSSLSocketFactory(tlsSocketFactory);
        } catch (Throwable ignored) {
        }
        initialized = true;
    }

    public static boolean isConscryptLoaded() {
        return conscryptLoaded;
    }

    public static OkHttpClient createOkHttpClient(Context context) {
        install(context);
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .connectionPool(new ConnectionPool(2, 60, TimeUnit.SECONDS))
                .followRedirects(true)
                .followSslRedirects(true)
                .connectionSpecs(Arrays.asList(
                        ConnectionSpec.MODERN_TLS,
                        ConnectionSpec.COMPATIBLE_TLS,
                        ConnectionSpec.CLEARTEXT
                ));

        if (tlsSocketFactory != null && compositeTrustManager != null) {
            builder.sslSocketFactory(tlsSocketFactory, compositeTrustManager);
        }
        return builder.build();
    }

    private static X509TrustManager createDefaultTrustManager(KeyStore keyStore) throws Exception {
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(keyStore);
        for (TrustManager tm : tmf.getTrustManagers()) {
            if (tm instanceof X509TrustManager) {
                return (X509TrustManager) tm;
            }
        }
        throw new IllegalStateException("No X509TrustManager found");
    }

    private static X509TrustManager createExtraRootsTrustManager(Context context) {
        if (context == null) {
            return null;
        }
        try (InputStream is = context.getResources().openRawResource(R.raw.modern_roots)) {
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            Collection<? extends Certificate> certs = cf.generateCertificates(is);

            KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
            ks.load(null, null);
            int idx = 0;
            for (Certificate cert : certs) {
                ks.setCertificateEntry("root_" + idx++, cert);
            }
            return createDefaultTrustManager(ks);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static final class CompositeX509TrustManager implements X509TrustManager {
        private final X509TrustManager systemTm;
        private final X509TrustManager extraTm;

        CompositeX509TrustManager(X509TrustManager systemTm, X509TrustManager extraTm) {
            this.systemTm = systemTm;
            this.extraTm = extraTm;
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            systemTm.checkClientTrusted(chain, authType);
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            if (extraTm != null) {
                try {
                    extraTm.checkServerTrusted(chain, authType);
                    return;
                } catch (CertificateException ignored) {
                }
            }
            systemTm.checkServerTrusted(chain, authType);
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            List<X509Certificate> all = new ArrayList<>();
            if (systemTm != null && systemTm.getAcceptedIssuers() != null) {
                all.addAll(Arrays.asList(systemTm.getAcceptedIssuers()));
            }
            if (extraTm != null && extraTm.getAcceptedIssuers() != null) {
                all.addAll(Arrays.asList(extraTm.getAcceptedIssuers()));
            }
            return all.toArray(new X509Certificate[0]);
        }
    }

    private static final class Tls12SocketFactory extends SSLSocketFactory {
        private static final String[] PREFERRED_PROTOCOLS = new String[]{
                "TLSv1.3", "TLSv1.2", "TLSv1.1", "TLSv1"
        };
        private final SSLSocketFactory delegate;

        Tls12SocketFactory(SSLSocketFactory delegate) {
            this.delegate = delegate;
        }

        @Override
        public String[] getDefaultCipherSuites() {
            return delegate.getDefaultCipherSuites();
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return delegate.getSupportedCipherSuites();
        }

        @Override
        public Socket createSocket() throws IOException {
            return patch(delegate.createSocket());
        }

        @Override
        public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
            return patch(delegate.createSocket(s, host, port, autoClose));
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return patch(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return patch(delegate.createSocket(host, port, localHost, localPort));
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return patch(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            return patch(delegate.createSocket(address, port, localAddress, localPort));
        }

        private static Socket patch(Socket socket) {
            if (socket instanceof SSLSocket) {
                SSLSocket sslSocket = (SSLSocket) socket;
                String[] supported = sslSocket.getSupportedProtocols();
                if (supported != null) {
                    List<String> supportedList = Arrays.asList(supported);
                    List<String> enabled = new ArrayList<>();
                    for (String p : PREFERRED_PROTOCOLS) {
                        if (supportedList.contains(p)) {
                            enabled.add(p);
                        }
                    }
                    if (!enabled.isEmpty()) {
                        sslSocket.setEnabledProtocols(enabled.toArray(new String[0]));
                    }
                }
            }
            return socket;
        }
    }
}
