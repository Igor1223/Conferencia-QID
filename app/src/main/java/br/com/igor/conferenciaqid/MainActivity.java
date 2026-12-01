package br.com.igor.conferenciaqid;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private final String[] setores = {"Mercearia","Bebidas","Hipel","Bazar","Carnes","Horti Fruti","Padaria","Congelados","Iogurte","Pescados","Aves","Outro Perecí","Lanchonete","Insumo","Furto"};
    private final EditText[] campos = new EditText[15];
    private EditText informado;
    private TextView totalView, diferencaView, statusView, dataView;
    private final Locale pt = new Locale("pt","BR");
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(new Locale("pt","BR"));
    private android.content.SharedPreferences prefs;
    private boolean restaurando = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("qid_b006", MODE_PRIVATE);
        montarTela();
        carregarDia();
        atualizar();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private TextView texto(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private LinearLayout coluna() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(18),dp(12),dp(18),dp(20)); return l;
    }
    private void montarTela() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = coluna(); root.setBackgroundColor(Color.rgb(246,248,251));
        scroll.addView(root);
        TextView titulo = texto("Conferência QID", 26, Color.rgb(20,42,72)); titulo.setTypeface(null,Typeface.BOLD); root.addView(titulo);
        TextView loja = texto("LOJA B006  •  CONFERÊNCIA DIÁRIA", 12, Color.rgb(75,98,125)); loja.setPadding(0,dp(4),0,dp(4)); root.addView(loja);
        dataView = texto("",14,Color.DKGRAY); root.addView(dataView);
        TextView sec = texto("Valores por setor",18,Color.rgb(20,42,72)); sec.setTypeface(null,Typeface.BOLD); sec.setPadding(0,dp(18),0,dp(8)); root.addView(sec);
        for (int i=0;i<setores.length;i++) {
            LinearLayout linha = new LinearLayout(this); linha.setGravity(Gravity.CENTER_VERTICAL); linha.setPadding(0,dp(3),0,dp(3));
            TextView nome = texto(setores[i],15,Color.rgb(40,52,68)); linha.addView(nome,new LinearLayout.LayoutParams(0,dp(50),1));
            EditText campo = new EditText(this); campo.setSingleLine(true); campo.setTextSize(16); campo.setHint("0,00"); campo.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); campo.setSelectAllOnFocus(false);
            campo.setPadding(dp(10),0,dp(10),0); campo.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(150,165,185)));
            linha.addView(campo,new LinearLayout.LayoutParams(dp(132),dp(48))); campos[i]=campo;
            root.addView(linha);
            View div = new View(this); div.setBackgroundColor(Color.rgb(225,230,237)); root.addView(div,new LinearLayout.LayoutParams(-1,dp(1)));
            final int idx=i; campo.addTextChangedListener(watcher(() -> { if (!restaurando) { salvarDia(); atualizar(); } }));
        }
        LinearLayout card = coluna(); card.setBackgroundColor(Color.WHITE); card.setPadding(dp(16),dp(14),dp(16),dp(14));
        TextView totalLabel=texto("TOTAL CALCULADO",12,Color.GRAY); card.addView(totalLabel);
        totalView=texto("R$ 0,00",27,Color.rgb(20,80,135)); totalView.setTypeface(null,Typeface.BOLD); card.addView(totalView);
        TextView infoLabel=texto("Total informado",14,Color.DKGRAY); infoLabel.setPadding(0,dp(14),0,dp(4)); card.addView(infoLabel);
        informado=new EditText(this); informado.setSingleLine(true); informado.setTextSize(18); informado.setHint("Digite o total informado"); informado.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL); card.addView(informado);
        informado.addTextChangedListener(watcher(() -> { if (!restaurando) { salvarDia(); atualizar(); } }));
        diferencaView=texto("Diferença: R$ 0,00",15,Color.DKGRAY); diferencaView.setPadding(0,dp(10),0,dp(3)); card.addView(diferencaView);
        statusView=texto("Informe os valores para conferir.",14,Color.DKGRAY); card.addView(statusView);
        root.addView(card,new LinearLayout.LayoutParams(-1,-2));
        Button copiar=botao("Copiar conferência para WhatsApp"); copiar.setOnClickListener(v -> copiarMensagem()); root.addView(copiar);
        Button historico=botao("Histórico e resumo mensal"); historico.setOnClickListener(v -> mostrarHistorico()); root.addView(historico);
        Button limpar=botao("Limpar valores de hoje"); limpar.setOnClickListener(v -> confirmarLimpeza()); root.addView(limpar);
        setContentView(scroll);
    }
    private Button botao(String s) { Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(14); return b; }
    private TextWatcher watcher(Runnable r) { return new TextWatcher(){ public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){r.run();} public void afterTextChanged(Editable e){} }; }
    private String hoje() { return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date()); }
    private String dataBr() { return new SimpleDateFormat("dd/MM/yyyy",pt).format(new Date()); }
    private long centavos(EditText e) {
        String s=e.getText().toString().trim().replace("R$","").replace(" ","");
        if (s.isEmpty()) return 0;
        s=s.replace(".","").replace(",",".");
        try { return Math.round(Double.parseDouble(s)*100.0); } catch(Exception ex) { return 0; }
    }
    private long soma() { long n=0; for(EditText e:campos)n+=centavos(e); return n; }
    private String br(long c) { return moeda.format(c/100.0); }
    private void atualizar() {
        long total=soma(), informadoC=centavos(informado);
        totalView.setText(br(total));
        boolean tem=informado.getText().toString().trim().length()>0;
        long dif=informadoC-total;
        if (!tem) { diferencaView.setText("Diferença: —"); statusView.setText("Informe o total para concluir a conferência."); statusView.setTextColor(Color.DKGRAY); }
        else if (dif==0) { diferencaView.setText("Diferença: R$ 0,00"); statusView.setText("✓ CONFERÊNCIA CORRETA"); statusView.setTextColor(Color.rgb(20,130,75)); }
        else { diferencaView.setText("Diferença: "+br(Math.abs(dif))+(dif>0?" a mais":" a menos")); statusView.setText("✕ OS VALORES NÃO CONFEREM"); statusView.setTextColor(Color.rgb(190,55,45)); }
    }
    private JSONObject registro() throws Exception {
        JSONObject o=new JSONObject(); o.put("date",dataBr()); o.put("total",soma()); o.put("informed",centavos(informado));
        for(int i=0;i<15;i++)o.put("s"+i,campos[i].getText().toString()); return o;
    }
    private void salvarDia() {
        try { JSONObject all=new JSONObject(prefs.getString("history","{}")); all.put(hoje(),registro()); prefs.edit().putString("history",all.toString()).apply(); } catch(Exception ignored) {}
    }
    private void carregarDia() {
        restaurando=true; dataView.setText("Data: "+dataBr()+"   |   Loja: B006");
        try { JSONObject all=new JSONObject(prefs.getString("history","{}")); JSONObject o=all.optJSONObject(hoje());
            if(o!=null){ for(int i=0;i<15;i++)campos[i].setText(o.optString("s"+i,"")); if(o.has("informed") && o.optLong("informed")>0) informado.setText(String.format(pt,"%.2f",o.optLong("informed")/100.0)); }
        } catch(Exception ignored){} restaurando=false;
    }
    private String mensagem() {
        StringBuilder b=new StringBuilder(); b.append("CONFERÊNCIA QID – B006\nData: ").append(dataBr()).append("\n\n");
        for(int i=0;i<15;i++) b.append(setores[i]).append(": ").append(br(centavos(campos[i]))).append("\n");
        b.append("\nTotal: ").append(br(soma())).append("\nConferido: ").append(br(centavos(informado))).append("\nStatus: CORRETO");
        return b.toString();
    }
    private void copiarMensagem() {
        if(informado.getText().toString().trim().isEmpty() || centavos(informado)!=soma()) { atualizar(); return; }
        ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE); cm.setPrimaryClip(ClipData.newPlainText("Conferência QID",mensagem()));
        new AlertDialog.Builder(this).setMessage("Conferência copiada. Agora é só colar no WhatsApp.").setPositiveButton("OK",null).show();
    }
    private void mostrarHistorico() {
        try {
            JSONObject all=new JSONObject(prefs.getString("history","{}")); String mes=new SimpleDateFormat("yyyy-MM",Locale.US).format(new Date());
            StringBuilder b=new StringBuilder("RESUMO DO MÊS\n\n"); long total=0; int dias=0;
            java.util.Iterator<String> it=all.keys(); while(it.hasNext()){String k=it.next(); if(k.startsWith(mes)){JSONObject o=all.getJSONObject(k); long t=o.optLong("total"); total+=t; dias++; b.append(o.optString("date",k)).append("  •  ").append(br(t)).append(o.optLong("total")==o.optLong("informed")?"  ✓":"  ✕").append("\n");}}
            b.append("\nDias registrados: ").append(dias).append("\nSoma dos totais: ").append(br(total));
            new AlertDialog.Builder(this).setTitle("Histórico B006").setMessage(b.toString()).setPositiveButton("Fechar",null).show();
        } catch(Exception e){new AlertDialog.Builder(this).setMessage("Nenhum registro encontrado.").setPositiveButton("OK",null).show();}
    }
    private void confirmarLimpeza() {
        new AlertDialog.Builder(this).setTitle("Limpar conferência?").setMessage("Os campos de hoje serão apagados.").setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(d,w)->{restaurando=true;for(EditText e:campos)e.setText("");informado.setText("");restaurando=false;salvarDia();atualizar();}).show();
    }
}
