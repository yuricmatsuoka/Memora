package br.edu.yuri.memora.rede;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Baseado no ApiClient da Aula 10 (HttpURLConnection + ExecutorService + Handler).
// Acrescentei o post() que envia JSON, porque o trabalho final cadastra as partidas por POST.
public final class ApiClient {
    public static final String BASE_URL = "https://ferdinandizdoom.com/trabalho_final/api/";

    // Texto do campo "grupo": separa as partidas do Memora das dos outros jogos no banco
    public static final String GRUPO = "memora-yuri";

    // No Logcat, filtre por "ApiClient" para ver as chamadas HTTP e o JSON enviado/recebido
    private static final String TAG = "ApiClient";

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler handler = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onSuccess(String resposta);
        void onError(String mensagem);
    }

    private ApiClient() { }

    public static void get(String arquivoPhp, Map<String, String> parametros, Callback callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                StringBuilder endereco = new StringBuilder(BASE_URL).append(arquivoPhp);
                if (parametros != null && !parametros.isEmpty()) {
                    endereco.append('?');
                    boolean primeiro = true;
                    for (Map.Entry<String, String> item : parametros.entrySet()) {
                        if (!primeiro) endereco.append('&');
                        primeiro = false;
                        endereco.append(URLEncoder.encode(item.getKey(), "UTF-8"));
                        endereco.append('=');
                        endereco.append(URLEncoder.encode(item.getValue(), "UTF-8"));
                    }
                }

                URL url = new URL(endereco.toString());
                Log.d(TAG, "GET " + url);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/json, text/plain");

                String resposta = lerResposta(conn);
                handler.post(() -> callback.onSuccess(resposta.trim()));
            } catch (Exception erro) {
                String mensagem = erro.getMessage() == null ? erro.toString() : erro.getMessage();
                handler.post(() -> callback.onError(mensagem));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void post(String arquivoPhp, JSONObject corpo, Callback callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(BASE_URL + arquivoPhp);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setDoOutput(true);
                // Cabeçalho pedido na documentação do WebService
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Accept", "application/json, text/plain");

                Log.d(TAG, "POST " + url + " JSON enviado: " + corpo);
                byte[] bytes = corpo.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream saida = conn.getOutputStream()) {
                    saida.write(bytes);
                }

                String resposta = lerResposta(conn);
                handler.post(() -> callback.onSuccess(resposta.trim()));
            } catch (Exception erro) {
                String mensagem = erro.getMessage() == null ? erro.toString() : erro.getMessage();
                handler.post(() -> callback.onError(mensagem));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    // Lê o corpo da resposta. Se o código HTTP não for 2xx, vira erro.
    private static String lerResposta(HttpURLConnection conn) throws IOException {
        int codigo = conn.getResponseCode();
        InputStream stream = codigo >= 200 && codigo < 300
                ? conn.getInputStream() : conn.getErrorStream();
        String resposta = lerTexto(stream);
        Log.d(TAG, "Resposta HTTP " + codigo + ": " + resposta.trim());
        if (codigo < 200 || codigo >= 300) {
            throw new IOException("HTTP " + codigo + " — " + resposta);
        }
        return resposta;
    }

    private static String lerTexto(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder texto = new StringBuilder();
        try (BufferedReader leitor = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = leitor.readLine()) != null) texto.append(linha).append('\n');
        }
        return texto.toString();
    }
}
