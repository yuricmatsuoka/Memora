# Memora

Jogo de memória de cores para Android, no estilo do clássico "Genius". Quatro botões coloridos piscam em sequência e o jogador precisa repetir a ordem antes que o cronômetro zere. A cada rodada certa, a sequência ganha mais uma cor.

Trabalho final da disciplina **Desenvolvimento de Aplicações Mobile**.

**Aluno:** Yuri Cassiano Matsuoka

| Item | Link |
|---|---|
| Repositório Git | https://github.com/yuricmatsuoka/Memora |
| APK | `Memora-debug.apk`, disponível na pasta do Drive abaixo |
| Vídeo de apresentação, transcrição, APK e projeto compactado | https://drive.google.com/drive/folders/1c0cucWeA-SuXxHUztX5Wi22s-g1wK_gC?usp=sharing |

## Regras do jogo

1. O jogo mostra a sequência: as cores acendem uma de cada vez, com som.
2. Quando aparecer **"Sua vez!"**, toque nas cores na mesma ordem.
3. O tempo para responder é um **tempo base + um tempo por cor** da sequência, e os dois dependem do nível.
4. Cada cor certa vale **10 pontos**. Ao completar a rodada, os segundos que sobraram viram bônus (**5 pontos por segundo**). Esses pontos são multiplicados conforme o nível.
5. A partir da 2ª rodada as cores piscam um pouco mais rápido.
6. A partida termina quando o jogador **erra uma cor** ou **o tempo acaba**.

### Níveis de dificuldade

O nível é escolhido na tela inicial e fica salvo para a próxima vez.

| Nível | Tempo base | Tempo por cor | Cor acesa (rodada 1 → mínimo) | Pontos |
|---|---|---|---|---|
| Fácil | 5 s | 1,5 s | 0,8 s → 0,45 s | ×1 |
| Normal | 3 s | 1 s | 0,6 s → 0,3 s | ×1,5 |
| Difícil | 2 s | 0,7 s | 0,45 s → 0,22 s | ×2 |

O multiplicador deixa o ranking justo: quem joga no Difícil ganha mais pontos pelo mesmo acerto.

## Requisitos do trabalho e onde estão no código

| Requisito | Onde está |
|---|---|
| Tela inicial com nome, logo, botões e recorde | `MainActivity` e `res/layout/activity_main.xml` |
| Mecânica com pontuação em tempo real, tempo limite e feedback visual | `JogoActivity` (`CountDownTimer`, `Handler`, `SoundPool`) |
| Nova partida após o término | `AlertDialog` de fim de partida em `JogoActivity.mostrarResultado` |
| Recorde local com `SharedPreferences` | `MainActivity` (leitura) e `JogoActivity.encerrarPartida` (gravação) |
| `AlertDialog` de fim de partida e de desistência | `JogoActivity.mostrarResultado` e `JogoActivity.confirmarDesistencia` |
| POST de partida em JSON | `JogoActivity.enviarPartida` + `rede/ApiClient.post` |
| GET de partidas em JSON | `HistoricoActivity.carregarPartidas` + `rede/ApiClient.get` |
| Histórico com `RecyclerView` (10 recentes, Top 10, medalhas no top 3) | `HistoricoActivity` + `adapter/PartidaAdapter` |
| Mensagem de lista vazia ou falha na consulta | `HistoricoActivity.mostrarLista` e `mostrarErro` |
| Funciona sem WebService | O recorde é salvo antes do envio; falhas só geram aviso |

## Funcionalidades

- **Tela inicial**: nome e logo do jogo, campo de apelido (carrega o último usado), escolha do nível (`RadioGroup`), recorde local e botões "Novo Jogo", "Histórico de Jogadas" e "Personalizar".
- **Níveis de dificuldade** (extra/AED): Fácil, Normal e Difícil mudam o tempo, a velocidade e os pontos.
- **Personalização** (extra/AED): o jogador escolhe o tema de cores dos botões (**Neon**, **Pastel** ou **Acessível**, com a paleta Okabe-Ito para quem tem daltonismo). A prévia muda na hora e a escolha fica salva no `SharedPreferences`.
- **Efeitos sonoros e animação** (extra/AED): um som para cada cor e outro para o erro (`SoundPool`), e uma animação de pulso na pontuação.
- **Partida**: pontuação, rodada e tempo atualizados na hora, barra do cronômetro (`CountDownTimer`), cores piscando (`Handler`) e sons.
- **Fim de partida**: `AlertDialog` com a pontuação final, as rodadas, a duração e o aviso de novo recorde, com os botões "Jogar Novamente" e "Voltar à Tela Inicial".
- **Desistência**: o botão "Desistir" ou o voltar do Android abrem um `AlertDialog` de confirmação, e a partida fica pausada. Se o jogador sair do app no meio da partida, ela é pausada e, na volta, a rodada atual é mostrada de novo.
- **Recorde local** com `SharedPreferences`: continua salvo mesmo offline e depois de fechar o app.
- **Ranking online**: cada partida terminada é enviada ao WebService (POST).
- **Histórico de Jogadas** (`RecyclerView`): alterna entre as **10 partidas mais recentes** e o **Top 10**. As 3 maiores pontuações da lista ganham medalha de ouro, prata e bronze.
- **Acessibilidade**: descrições para leitores de tela (TalkBack) nos botões coloridos, no logo e no histórico, em que cada partida é lida como uma frase única (jogador, pontos, data e duração). As mensagens de erro e de lista vazia são anunciadas automaticamente.

## Integração com o WebService

WebService didático do professor: `https://ferdinandizdoom.com/trabalho_final/api/jogadas.php`

A comunicação usa `HttpURLConnection` com `ExecutorService` e `Handler`, igual ao `ApiClient` da Aula 10. O JSON é montado e lido com `org.json`.

**POST: cadastrar partida** (cabeçalho `Content-Type: application/json`)

```json
{
  "jogador": "Yuri",
  "grupo": "memora-yuri",
  "pontuacao": 150,
  "duracao": 60,
  "data": "2026-12-03",
  "novo_recorde": true
}
```

**GET: consultar partidas**: `jogadas.php?grupo=memora-yuri`

```json
{"sucesso": true, "jogadas": [{"id": 1, "jogador": "Yuri", "grupo": "memora-yuri", "data": "2026-12-03", "pontuacao": 150, "duracao": 60}]}
```

- O campo **grupo** (`memora-yuri`) separa as partidas do Memora das partidas dos outros jogos no banco compartilhado. Ele fica em `ApiClient.GRUPO`.
- O app faz um único GET. As duas listas são montadas em Java: "Recentes" ordena o `ArrayList` pelo `id` (maior primeiro, ou seja, partida mais nova primeiro) e "Top 10" ordena por pontuação. As duas mostram apenas as 10 primeiras.
- **Tolerância a falhas**: as requisições rodam fora da thread principal e têm tempo limite de 8 segundos, então o jogo não trava sem internet. O recorde local é salvo antes do envio. Se o envio falhar, aparece um `Toast` avisando. No histórico, falhas de conexão mostram uma mensagem e o botão "Tentar novamente".
- **Novo recorde**: o enunciado pede essa informação no POST, então ela vai no campo `novo_recorde` (true/false). A documentação da API não lista esse campo, e o servidor pode não guardá-lo. Por isso o novo recorde também aparece no `AlertDialog` de fim de partida e fica salvo no aparelho.

### Como ver as chamadas HTTP e o JSON

1. No Android Studio, abra a janela **Logcat** (View > Tool Windows > Logcat).
2. No campo de busca, digite `tag:ApiClient`.
3. Jogue uma partida até o fim: aparecem a linha `POST ...` com o JSON enviado e a linha `Resposta HTTP 200: ...` com o retorno do servidor.
4. Abra o **Histórico de Jogadas**: aparecem o `GET ...?grupo=memora-yuri` e a resposta em JSON.
5. Para ver o JSON bruto, abra no navegador: `https://ferdinandizdoom.com/trabalho_final/api/jogadas.php?grupo=memora-yuri`

## Tecnologias

- Java e layouts XML (Android Studio), sem Kotlin e sem Jetpack Compose
- Android 8.1 (API 27) ou superior
- `AppCompatActivity`, `findViewById`, `RecyclerView`, `AlertDialog`
- `SharedPreferences`, `CountDownTimer`, `Handler`, `SoundPool`
- `HttpURLConnection` + `org.json`

## Estrutura do projeto

```
app/src/main/java/br/edu/yuri/memora/
├── MainActivity.java          tela inicial (apelido, recorde, navegação)
├── JogoActivity.java          partida (sequência, cronômetro, pontuação, diálogos, POST)
├── HistoricoActivity.java     histórico (GET, filtros Recentes/Top 10)
├── PersonalizarActivity.java  escolha do tema de cores
├── util/Temas.java            cores e logo de cada tema
├── adapter/PartidaAdapter.java
├── model/Partida.java
└── rede/ApiClient.java        GET e POST no WebService

app/src/main/res/
├── layout/   activity_main, activity_jogo, activity_historico, activity_personalizar, item_partida
├── raw/      sons das 4 cores e do erro
├── anim/     pulsar.xml (efeito na pontuação)
└── drawable/ logos dos temas, ícone, fundo em degradê e botões arredondados
```

## Como executar

1. Abrir o projeto no Android Studio.
2. Esperar o Gradle sincronizar.
3. Rodar em um emulador ou celular com Android 8.1 ou superior, com internet para o ranking online.

Para instalar direto pelo APK, copie `Memora-debug.apk` para o celular e permita a instalação de fontes desconhecidas.
