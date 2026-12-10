package br.edu.yuri.memora;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

import br.edu.yuri.memora.rede.ApiClient;
import br.edu.yuri.memora.util.Temas;

public class JogoActivity extends AppCompatActivity {

    public static final String EXTRA_APELIDO = "br.edu.yuri.memora.APELIDO";
    public static final String EXTRA_NIVEL = "br.edu.yuri.memora.NIVEL";

    // Níveis de dificuldade (o escolhido fica salvo no SharedPreferences pela MainActivity)
    public static final int NIVEL_FACIL = 0;
    public static final int NIVEL_NORMAL = 1;
    public static final int NIVEL_DIFICIL = 2;
    private static final String TAG = "JogoActivity";

    // Posição de cada cor nos vetores de botões e de sons
    private static final int VERDE = 0;
    private static final int VERMELHO = 1;
    private static final int AMARELO = 2;
    private static final int AZUL = 3;

    // Tempos em milissegundos
    private static final int ESPERA_ANTES_DA_SEQUENCIA = 700;
    private static final int REDUCAO_POR_RODADA = 30;
    private static final int INTERVALO_ENTRE_CORES = 250;
    private static final int TEMPO_TOQUE = 200;
    private static final int PAUSA_ENTRE_RODADAS = 900;

    // Pontos base (multiplicados conforme o nível)
    private static final int PONTOS_POR_COR = 10;
    private static final int BONUS_POR_SEGUNDO = 5;

    private static final float ACESO = 1f;
    private static final float APAGADO = 0.3f;

    // Volume dos efeitos: 1f = volume cheio do arquivo
    private static final float VOLUME_SONS = 0.8f;

    private TextView textJogador;
    private TextView textPontuacao;
    private TextView textRodada;
    private TextView textTempo;
    private TextView textStatus;
    private ProgressBar progressTempo;
    private Button buttonDesistir;
    private final View[] botoes = new View[4];

    // SoundPool: feito para efeitos curtos. Toca na hora e sem estalos,
    // mesmo quando um som começa antes do outro terminar.
    private SoundPool sons;
    private final int[] idSonsCores = new int[4];
    private int idSomErro;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random sorteio = new Random();
    private final ArrayList<Integer> sequencia = new ArrayList<>();
    private CountDownTimer cronometro;
    private Animation animacaoPontos;
    private SharedPreferences preferencias;

    private String apelido;
    private int nivel;

    // Valores que dependem do nível (preenchidos em configurarNivel)
    private int tempoBase;          // ms que o jogador tem de "folga" em toda rodada
    private int tempoPorCor;        // ms a mais para cada cor da sequência
    private int tempoAcesoInicial;  // quanto tempo cada cor fica acesa na rodada 1
    private int tempoAcesoMinimo;   // limite de velocidade da sequência
    private float multiplicador;    // multiplica os pontos (nível difícil vale mais)
    private int pontuacao;
    private int pontuacaoInicioRodada;
    private int posicaoJogador; // qual posição da sequência o jogador precisa acertar agora
    private long tempoRestante;
    private long inicioDaPartida;
    private boolean vezDoJogador;
    private boolean partidaEncerrada;
    private boolean pausada;
    private boolean saiuDaTela;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_jogo);
        Log.d(TAG, "onCreate");

        if (!receberDados()) {
            return;
        }

        textJogador = findViewById(R.id.textJogador);
        textPontuacao = findViewById(R.id.textPontuacao);
        textRodada = findViewById(R.id.textRodada);
        textTempo = findViewById(R.id.textTempo);
        textStatus = findViewById(R.id.textStatus);
        progressTempo = findViewById(R.id.progressTempo);
        buttonDesistir = findViewById(R.id.buttonDesistir);
        botoes[VERDE] = findViewById(R.id.buttonVerde);
        botoes[VERMELHO] = findViewById(R.id.buttonVermelho);
        botoes[AMARELO] = findViewById(R.id.buttonAmarelo);
        botoes[AZUL] = findViewById(R.id.buttonAzul);

        preferencias = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);
        aplicarTema();
        animacaoPontos = AnimationUtils.loadAnimation(this, R.anim.pulsar);
        textJogador.setText(getString(R.string.jogador_formato, apelido, nomeDoNivel()));

        criarSons();
        configurarAcoes();
        iniciarPartida();
    }

    // Sem apelido não dá para registrar a partida, então a tela fecha.
    private boolean receberDados() {
        apelido = getIntent().getStringExtra(EXTRA_APELIDO);
        nivel = getIntent().getIntExtra(EXTRA_NIVEL, NIVEL_NORMAL);
        configurarNivel();
        if (apelido == null || apelido.trim().isEmpty()) {
            Toast.makeText(this, R.string.erro_dados_invalidos, Toast.LENGTH_SHORT).show();
            finish();
            return false;
        }
        return true;
    }

    // Pinta os 4 botões com as cores do tema escolhido na tela Personalizar
    private void aplicarTema() {
        int tema = preferencias.getInt(MainActivity.CHAVE_TEMA, Temas.TEMA_NEON);
        int[] cores = Temas.cores(tema);
        for (int i = 0; i < botoes.length; i++) {
            int cor = ContextCompat.getColor(this, cores[i]);
            ViewCompat.setBackgroundTintList(botoes[i], ColorStateList.valueOf(cor));
        }
    }

    // Tabela dos níveis: tempo para responder, velocidade da sequência e pontos
    private void configurarNivel() {
        if (nivel == NIVEL_FACIL) {
            tempoBase = 5000;
            tempoPorCor = 1500;
            tempoAcesoInicial = 800;
            tempoAcesoMinimo = 450;
            multiplicador = 1f;
        } else if (nivel == NIVEL_DIFICIL) {
            tempoBase = 2000;
            tempoPorCor = 700;
            tempoAcesoInicial = 450;
            tempoAcesoMinimo = 220;
            multiplicador = 2f;
        } else {
            nivel = NIVEL_NORMAL;
            tempoBase = 3000;
            tempoPorCor = 1000;
            tempoAcesoInicial = 600;
            tempoAcesoMinimo = 300;
            multiplicador = 1.5f;
        }
    }

    private String nomeDoNivel() {
        if (nivel == NIVEL_FACIL) {
            return getString(R.string.nivel_facil);
        } else if (nivel == NIVEL_DIFICIL) {
            return getString(R.string.nivel_dificil);
        } else {
            return getString(R.string.nivel_normal);
        }
    }

    // Carrega os 5 sons uma vez só; o load() devolve um id usado depois no play().
    private void criarSons() {
        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        sons = new SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(atributos)
                .build();

        idSonsCores[VERDE] = sons.load(this, R.raw.som_verde, 1);
        idSonsCores[VERMELHO] = sons.load(this, R.raw.som_vermelho, 1);
        idSonsCores[AMARELO] = sons.load(this, R.raw.som_amarelo, 1);
        idSonsCores[AZUL] = sons.load(this, R.raw.som_azul, 1);
        idSomErro = sons.load(this, R.raw.som_erro, 1);
    }

    private void configurarAcoes() {
        for (int i = 0; i < botoes.length; i++) {
            int cor = i;
            botoes[i].setOnClickListener(view -> aoTocarCor(cor));
        }
        buttonDesistir.setOnClickListener(view -> confirmarDesistencia());

        // Botão (ou gesto) de voltar do Android: pede confirmação em vez de sair direto
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmarDesistencia();
            }
        });
    }

    // Zera tudo e começa da rodada 1 (também é usado pelo "Jogar Novamente").
    private void iniciarPartida() {
        handler.removeCallbacksAndMessages(null);
        pararCronometro();
        apagarTodas();

        sequencia.clear();
        pontuacao = 0;
        partidaEncerrada = false;
        pausada = false;
        inicioDaPartida = System.currentTimeMillis();

        proximaRodada();
    }

    // Cada rodada acrescenta uma cor sorteada no fim da sequência.
    private void proximaRodada() {
        sequencia.add(sorteio.nextInt(4));
        pontuacaoInicioRodada = pontuacao;
        posicaoJogador = 0;
        atualizarPlacar();
        mostrarSequencia();
    }

    // Agenda no Handler o "acende e apaga" de cada cor, uma depois da outra.
    // Quanto maior a rodada, mais rápido as cores piscam (até um limite).
    private void mostrarSequencia() {
        vezDoJogador = false;
        textStatus.setText(R.string.status_observe);
        textStatus.setTextColor(ContextCompat.getColor(this, R.color.destaque));

        // Enquanto mostra a sequência, o cronômetro aparece cheio
        tempoRestante = calcularTempoLimite();
        progressTempo.setMax((int) tempoRestante);
        atualizarTempo();

        int rodada = sequencia.size();
        int tempoAceso = Math.max(tempoAcesoMinimo,
                tempoAcesoInicial - (rodada - 1) * REDUCAO_POR_RODADA);
        int passo = tempoAceso + INTERVALO_ENTRE_CORES;

        for (int i = 0; i < sequencia.size(); i++) {
            int cor = sequencia.get(i);
            long inicio = ESPERA_ANTES_DA_SEQUENCIA + (long) i * passo;
            handler.postDelayed(() -> acenderCor(cor), inicio);
            handler.postDelayed(() -> apagarCor(cor), inicio + tempoAceso);
        }

        long fim = ESPERA_ANTES_DA_SEQUENCIA + (long) sequencia.size() * passo;
        handler.postDelayed(this::comecarVezDoJogador, fim);
    }

    private void comecarVezDoJogador() {
        posicaoJogador = 0;
        vezDoJogador = true;
        textStatus.setText(R.string.status_sua_vez);
        textStatus.setTextColor(ContextCompat.getColor(this, R.color.verde_aceso));
        iniciarCronometro();
    }

    private void aoTocarCor(int cor) {
        // Toques fora da vez do jogador (enquanto a sequência pisca) são ignorados
        if (!vezDoJogador) {
            return;
        }

        if (cor != sequencia.get(posicaoJogador)) {
            encerrarPartida(false);
            return;
        }

        acenderCor(cor);
        handler.postDelayed(() -> apagarCor(cor), TEMPO_TOQUE);

        posicaoJogador++;
        pontuacao += Math.round(PONTOS_POR_COR * multiplicador);
        atualizarPontuacao();

        if (posicaoJogador == sequencia.size()) {
            concluirRodada();
        }
    }

    private void concluirRodada() {
        vezDoJogador = false;
        pararCronometro();

        // Bônus pelos segundos que sobraram: responder rápido vale mais
        int bonus = Math.round((tempoRestante / 1000) * BONUS_POR_SEGUNDO * multiplicador);
        pontuacao += bonus;
        atualizarPontuacao();
        textStatus.setText(getString(R.string.status_acertou, bonus));

        handler.postDelayed(this::proximaRodada, PAUSA_ENTRE_RODADAS);
    }

    // ---------- Cronômetro ----------

    // Tempo limite da vez do jogador: tempo base + um tempo para cada cor (depende do nível)
    private long calcularTempoLimite() {
        return tempoBase + (long) sequencia.size() * tempoPorCor;
    }

    private void iniciarCronometro() {
        pararCronometro();
        // onTick é chamado a cada 100 ms para a barra andar de forma suave
        cronometro = new CountDownTimer(calcularTempoLimite(), 100) {
            @Override
            public void onTick(long millisRestantes) {
                tempoRestante = millisRestantes;
                atualizarTempo();
            }

            @Override
            public void onFinish() {
                tempoRestante = 0;
                atualizarTempo();
                encerrarPartida(true);
            }
        };
        cronometro.start();
    }

    private void pararCronometro() {
        if (cronometro != null) {
            cronometro.cancel();
            cronometro = null;
        }
    }

    private void atualizarTempo() {
        // Arredonda para cima: com 2,3 s restantes a tela mostra 3s
        long segundos = (tempoRestante + 999) / 1000;
        textTempo.setText(getString(R.string.tempo_formato, segundos));
        progressTempo.setProgress((int) tempoRestante);

        // Nos últimos 3 segundos o tempo fica vermelho
        int cor = segundos <= 3 ? R.color.erro : R.color.texto;
        textTempo.setTextColor(ContextCompat.getColor(this, cor));
    }

    // ---------- Placar, cores e sons ----------

    private void atualizarPlacar() {
        textPontuacao.setText(String.valueOf(pontuacao));
        textRodada.setText(String.valueOf(sequencia.size()));
    }

    private void atualizarPontuacao() {
        textPontuacao.setText(String.valueOf(pontuacao));
        textPontuacao.startAnimation(animacaoPontos);
    }

    private void acenderCor(int cor) {
        botoes[cor].setAlpha(ACESO);
        tocarSom(idSonsCores[cor]);
    }

    private void apagarCor(int cor) {
        botoes[cor].setAlpha(APAGADO);
    }

    private void apagarTodas() {
        for (View botao : botoes) {
            botao.setAlpha(APAGADO);
        }
    }

    private void tocarSom(int idSom) {
        if (sons == null || idSom == 0) {
            return;
        }
        // play(id, volume esquerdo, volume direito, prioridade, repetições, velocidade)
        sons.play(idSom, VOLUME_SONS, VOLUME_SONS, 1, 0, 1f);
    }

    // ---------- Pausa e desistência ----------

    private boolean partidaEmAndamento() {
        return !partidaEncerrada && !pausada;
    }

    // Para tudo: cronômetro, sequência agendada no Handler e luzes acesas.
    private void pausarPartida() {
        pausada = true;
        vezDoJogador = false;
        pararCronometro();
        handler.removeCallbacksAndMessages(null);
        apagarTodas();
    }

    // Se a rodada já estava completa, segue para a próxima. Senão, a rodada atual é
    // mostrada de novo e os pontos voltam ao que eram no começo dela (para não ganhar 2 vezes).
    private void retomarPartida() {
        pausada = false;
        if (posicaoJogador == sequencia.size()) {
            proximaRodada();
        } else {
            pontuacao = pontuacaoInicioRodada;
            posicaoJogador = 0;
            atualizarPlacar();
            mostrarSequencia();
        }
    }

    private void confirmarDesistencia() {
        if (partidaEncerrada) {
            finish();
            return;
        }
        pausarPartida();

        new AlertDialog.Builder(this)
                .setTitle(R.string.pausa_titulo)
                .setMessage(R.string.pausa_mensagem)
                .setPositiveButton(R.string.btn_continuar, (dialog, which) -> retomarPartida())
                .setNegativeButton(R.string.btn_desistir, (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    // ---------- Fim da partida ----------

    private void encerrarPartida(boolean acabouTempo) {
        if (partidaEncerrada) {
            return;
        }
        partidaEncerrada = true;
        vezDoJogador = false;
        pararCronometro();
        handler.removeCallbacksAndMessages(null);
        apagarTodas();

        // Acende a cor que era a certa e toca o som de erro
        botoes[sequencia.get(posicaoJogador)].setAlpha(ACESO);
        tocarSom(idSomErro);
        textStatus.setText(acabouTempo ? R.string.status_tempo_esgotado : R.string.status_errou);
        textStatus.setTextColor(ContextCompat.getColor(this, R.color.erro));

        int duracao = (int) ((System.currentTimeMillis() - inicioDaPartida) / 1000);

        // Recorde local: só grava se a pontuação passou do recorde salvo
        int recordeAnterior = preferencias.getInt(MainActivity.CHAVE_RECORDE, 0);
        boolean novoRecorde = pontuacao > recordeAnterior;
        if (novoRecorde) {
            preferencias.edit()
                    .putInt(MainActivity.CHAVE_RECORDE, pontuacao)
                    .apply();
        }

        enviarPartida(duracao, novoRecorde);
        mostrarResultado(acabouTempo, duracao, novoRecorde, recordeAnterior);
    }

    private void mostrarResultado(boolean acabouTempo, int duracao,
                                  boolean novoRecorde, int recordeAnterior) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        int rodadasCompletas = sequencia.size() - 1;
        String mensagem = getString(R.string.fim_mensagem, pontuacao, rodadasCompletas, duracao, nomeDoNivel());
        if (novoRecorde) {
            mensagem += "\n\n" + getString(R.string.fim_novo_recorde);
        } else {
            mensagem += "\n\n" + getString(R.string.fim_recorde_atual, recordeAnterior);
        }

        new AlertDialog.Builder(this)
                .setTitle(acabouTempo ? R.string.fim_titulo_tempo : R.string.fim_titulo_erro)
                .setMessage(mensagem)
                .setPositiveButton(R.string.btn_jogar_novamente, (dialog, which) -> iniciarPartida())
                .setNegativeButton(R.string.btn_voltar_inicio, (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    // POST no WebService. Roda em segundo plano (ApiClient), então o jogo não trava
    // se estiver offline ou se o servidor demorar.
    private void enviarPartida(int duracao, boolean novoRecorde) {
        String data = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        JSONObject corpo = new JSONObject();
        try {
            corpo.put("jogador", apelido);
            corpo.put("grupo", ApiClient.GRUPO);
            corpo.put("pontuacao", pontuacao);
            corpo.put("duracao", duracao);
            corpo.put("data", data);
            // Pedido no enunciado; não aparece na documentação da API (o servidor pode ignorar)
            corpo.put("novo_recorde", novoRecorde);
        } catch (JSONException erro) {
            Log.e(TAG, "Erro ao montar o JSON", erro);
            return;
        }

        // Contexto do aplicativo: o Toast aparece mesmo se o jogador já tiver saído desta tela
        Context contexto = getApplicationContext();

        ApiClient.post("jogadas.php", corpo, new ApiClient.Callback() {
            @Override
            public void onSuccess(String resposta) {
                boolean salvou = true;
                try {
                    salvou = new JSONObject(resposta).optBoolean("sucesso", true);
                } catch (JSONException erro) {
                    // Resposta sem JSON: vale o código HTTP, que já foi de sucesso
                }

                if (salvou) {
                    Toast.makeText(contexto, R.string.envio_ok, Toast.LENGTH_SHORT).show();
                } else {
                    Log.w(TAG, "Servidor recusou a partida: " + resposta);
                    Toast.makeText(contexto, R.string.envio_falhou, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onError(String mensagem) {
                Log.w(TAG, "Falha ao enviar partida: " + mensagem);
                Toast.makeText(contexto, R.string.envio_falhou, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------- Ciclo de vida ----------

    // Saiu do app no meio da partida (botão Home, ligação, tela apagou): pausa tudo.
    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
        if (partidaEmAndamento()) {
            pausarPartida();
            saiuDaTela = true;
        }
    }

    // Na volta, pergunta se quer continuar ou desistir.
    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        if (saiuDaTela) {
            saiuDaTela = false;
            confirmarDesistencia();
        }
    }

    // release() libera os sons da memória quando a tela é destruída.
    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        pararCronometro();
        if (sons != null) {
            sons.release();
            sons = null;
        }
        Log.d(TAG, "onDestroy");
    }
}
