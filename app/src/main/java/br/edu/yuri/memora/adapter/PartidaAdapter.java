package br.edu.yuri.memora.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import br.edu.yuri.memora.R;
import br.edu.yuri.memora.model.Partida;

public class PartidaAdapter extends RecyclerView.Adapter<PartidaAdapter.ViewHolder> {

    private final List<Partida> lista;

    public PartidaAdapter(List<Partida> lista) {
        this.lista = lista;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_partida, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Partida partida = lista.get(position);
        Context contexto = holder.itemView.getContext();

        holder.textJogador.setText(partida.getJogador());
        holder.textDetalhes.setText(contexto.getString(R.string.item_detalhes,
                formatarData(partida.getData()), partida.getDuracao()));
        holder.textPontuacao.setText(contexto.getString(R.string.item_pontos, partida.getPontuacao()));

        // TalkBack lê o item inteiro de uma vez, com a posição da medalha quando houver
        String dataFalada = formatarData(partida.getData());
        if (partida.getMedalha() > 0) {
            holder.itemView.setContentDescription(contexto.getString(
                    R.string.desc_item_partida_medalha, partida.getMedalha(),
                    partida.getJogador(), partida.getPontuacao(), dataFalada, partida.getDuracao()));
        } else {
            holder.itemView.setContentDescription(contexto.getString(
                    R.string.desc_item_partida, partida.getJogador(),
                    partida.getPontuacao(), dataFalada, partida.getDuracao()));
        }

        // Top 3 da lista: medalha colorida e pontuação na cor da medalha
        int medalha = partida.getMedalha();
        if (medalha > 0) {
            int cor = ContextCompat.getColor(contexto, corDaMedalha(medalha));
            holder.textMedalha.setText(contexto.getString(R.string.item_medalha, medalha));
            ViewCompat.setBackgroundTintList(holder.textMedalha, ColorStateList.valueOf(cor));
            holder.textMedalha.setVisibility(View.VISIBLE);
            holder.textPontuacao.setTextColor(cor);
        } else {
            // INVISIBLE (e não GONE) para todos os itens ficarem alinhados
            holder.textMedalha.setVisibility(View.INVISIBLE);
            holder.textPontuacao.setTextColor(ContextCompat.getColor(contexto, R.color.destaque));
        }
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    public void atualizarLista(List<Partida> novaLista) {
        lista.clear();
        lista.addAll(novaLista);
        notifyDataSetChanged();
    }

    private int corDaMedalha(int medalha) {
        if (medalha == 1) {
            return R.color.ouro;
        } else if (medalha == 2) {
            return R.color.prata;
        } else {
            return R.color.bronze;
        }
    }

    // A API manda a data como 2026-11-24; na tela fica 24/11/2026
    private String formatarData(String data) {
        String[] partes = data.split("-");
        if (partes.length != 3) {
            return data;
        }
        return partes[2] + "/" + partes[1] + "/" + partes[0];
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textMedalha, textJogador, textDetalhes, textPontuacao;

        ViewHolder(View itemView) {
            super(itemView);
            textMedalha = itemView.findViewById(R.id.textMedalha);
            textJogador = itemView.findViewById(R.id.textJogador);
            textDetalhes = itemView.findViewById(R.id.textDetalhes);
            textPontuacao = itemView.findViewById(R.id.textPontuacao);
        }
    }
}
