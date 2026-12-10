package br.edu.yuri.memora;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.edu.yuri.memora.adapter.PartidaAdapter;
import br.edu.yuri.memora.model.Partida;
import br.edu.yuri.memora.rede.ApiClient;

public class HistoricoActivity extends AppCompatActivity {

    private static final String TAG = "HistoricoActivity";
    private static final int TAMANHO_LISTA = 10;

    private TextView textDescricaoLista;
    private TextView textMensagem;
    private ProgressBar progressCarregando;
    private Button buttonRecentes;
    private Button buttonTop10;
    private Button buttonTentarNovamente;
    private Button buttonVoltar;

    private PartidaAdapter adapter;
    private final ArrayList<Partida> todasPartidas = new ArrayList<>();
    private boolean mostrandoTop10 = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historico);
        Log.d(TAG, "onCreate");

        textDescricaoLista = findViewById(R.id.textDescricaoLista);
        textMensagem = findViewById(R.id.textMensagem);
        progressCarregando = findViewById(R.id.progressCarregando);
        buttonRecentes = findViewById(R.id.buttonRecentes);
        buttonTop10 = findViewById(R.id.buttonTop10);
        buttonTentarNovamente = findViewById(R.id.buttonTentarNovamente);
        buttonVoltar = findViewById(R.id.buttonVoltar);

        RecyclerView recycler = findViewById(R.id.recyclerPartidas);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PartidaAdapter(new ArrayList<>());
        recycler.setAdapter(adapter);

        buttonRecentes.setOnClickListener(view -> {
            mostrandoTop10 = false;
            mostrarLista();
        });
        buttonTop10.setOnClickListener(view -> {
            mostrandoTop10 = true;
            mostrarLista();
        });
        buttonTentarNovamente.setOnClickListener(view -> carregarPartidas());
        buttonVoltar.setOnClickListener(view -> finish());

        carregarPartidas();
    }

    // Um único GET traz as partidas do nosso grupo. Os dois filtros (Recentes e Top 10)
    // são montados em Java a partir dessa mesma lista, sem buscar de novo no servidor.
    private void carregarPartidas() {
        ocupado(true);
        textMensagem.setText(R.string.historico_carregando);
        textMensagem.setVisibility(View.VISIBLE);
        buttonTentarNovamente.setVisibility(View.GONE);

        Map<String, String> parametros = new LinkedHashMap<>();
        parametros.put("grupo", ApiClient.GRUPO);

        ApiClient.get("jogadas.php", parametros, new ApiClient.Callback() {
            @Override
            public void onSuccess(String resposta) {
                if (isFinishing() || isDestroyed()) return;
                ocupado(false);
                try {
                    lerPartidas(resposta);
                    mostrarLista();
                } catch (JSONException erro) {
                    Log.e(TAG, "JSON inválido: " + resposta, erro);
                    mostrarErro();
                }
            }

            @Override
            public void onError(String mensagem) {
                if (isFinishing() || isDestroyed()) return;
                ocupado(false);
                Log.e(TAG, "Falha de conexão: " + mensagem);
                mostrarErro();
            }
        });
    }

    // Formato da resposta: {"sucesso":true,"jogadas":[{"id":1,"jogador":"...", ...}]}
    private void lerPartidas(String resposta) throws JSONException {
        JSONObject raiz = new JSONObject(resposta);
        if (!raiz.optBoolean("sucesso", false)) {
            throw new JSONException("O servidor respondeu sucesso = false");
        }

        JSONArray jogadas = raiz.getJSONArray("jogadas");
        todasPartidas.clear();
        for (int i = 0; i < jogadas.length(); i++) {
            JSONObject obj = jogadas.getJSONObject(i);
            todasPartidas.add(new Partida(
                    obj.getInt("id"),
                    obj.getString("jogador"),
                    obj.optString("data", ""),
                    obj.getInt("pontuacao"),
                    obj.getInt("duracao")));
        }
        if (!todasPartidas.isEmpty()) {
            Log.d(TAG, "Ordem recebida da API: primeiro id=" + todasPartidas.get(0).getId()
                    + ", ultimo id=" + todasPartidas.get(todasPartidas.size() - 1).getId()
                    + ", total=" + todasPartidas.size());
        }
    }

    private void mostrarLista() {
        ArrayList<Partida> lista = new ArrayList<>(todasPartidas);
        if (mostrandoTop10) {
            ordenarPorPontuacao(lista);
            textDescricaoLista.setText(R.string.historico_desc_top10);
        } else {
            // Não confio na ordem da API: o id maior é a partida mais nova
            ordenarPorMaisRecente(lista);
            textDescricaoLista.setText(R.string.historico_desc_recentes);
        }

        // Fica só com as 10 primeiras
        ArrayList<Partida> exibidas = new ArrayList<>(
                lista.subList(0, Math.min(TAMANHO_LISTA, lista.size())));

        marcarMedalhas(exibidas);
        adapter.atualizarLista(exibidas);
        pintarFiltros();

        if (exibidas.isEmpty()) {
            textMensagem.setText(R.string.historico_vazio);
            textMensagem.setVisibility(View.VISIBLE);
        } else {
            textMensagem.setVisibility(View.GONE);
        }
    }

    // As 3 maiores pontuações entre as partidas que estão na tela ganham medalha.
    private void marcarMedalhas(List<Partida> exibidas) {
        ArrayList<Partida> ordenadas = new ArrayList<>(exibidas);
        ordenarPorPontuacao(ordenadas);

        for (Partida partida : exibidas) {
            partida.setMedalha(0);
        }
        for (int i = 0; i < ordenadas.size() && i < 3; i++) {
            ordenadas.get(i).setMedalha(i + 1);
        }
    }

    // Partida mais nova primeiro (o id é gerado em ordem crescente pelo servidor)
    private void ordenarPorMaisRecente(List<Partida> lista) {
        Collections.sort(lista, (a, b) -> Integer.compare(b.getId(), a.getId()));
    }

    // Maior pontuação primeiro
    private void ordenarPorPontuacao(List<Partida> lista) {
        Collections.sort(lista, (a, b) -> Integer.compare(b.getPontuacao(), a.getPontuacao()));
    }

    private void mostrarErro() {
        todasPartidas.clear();
        adapter.atualizarLista(new ArrayList<>());
        textMensagem.setText(R.string.historico_erro);
        textMensagem.setVisibility(View.VISIBLE);
        buttonTentarNovamente.setVisibility(View.VISIBLE);
        habilitarFiltros(false);
    }

    private void ocupado(boolean carregando) {
        progressCarregando.setVisibility(carregando ? View.VISIBLE : View.GONE);
        habilitarFiltros(!carregando);
    }

    private void habilitarFiltros(boolean habilitar) {
        float opacidade = habilitar ? 1f : 0.4f;
        buttonRecentes.setEnabled(habilitar);
        buttonTop10.setEnabled(habilitar);
        buttonRecentes.setAlpha(opacidade);
        buttonTop10.setAlpha(opacidade);
    }

    // O filtro selecionado fica preenchido; o outro fica só com o texto colorido
    private void pintarFiltros() {
        pintarBotao(buttonRecentes, !mostrandoTop10);
        pintarBotao(buttonTop10, mostrandoTop10);
    }

    private void pintarBotao(Button botao, boolean selecionado) {
        int fundo = selecionado ? R.drawable.bg_botao_principal : R.drawable.bg_botao_secundario;
        int texto = selecionado ? R.color.fundo : R.color.destaque;
        botao.setBackgroundResource(fundo);
        botao.setTextColor(ContextCompat.getColor(this, texto));
    }
}
