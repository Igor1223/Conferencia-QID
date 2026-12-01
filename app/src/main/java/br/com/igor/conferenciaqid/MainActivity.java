package br.com.igor.conferenciaqid;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.math.BigDecimal;
import java.text.*;
import java.util.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    private static final int WINE=Color.rgb(105,8,31), WINE_DARK=Color.rgb(72,5,22), GOLD=Color.rgb(211,164,77), CREAM=Color.rgb(250,246,237), INK=Color.rgb(52,43,42);
    private final String[] sectors={"Mercearia","Bebidas","Hipel","Bazar","Carnes","Horti Fruti","Padaria","Congelados","Iogurte","Pescados","Aves","Outro Perecí","Lanchonete","Insumo","Furto"};
    private final EditText[] fields=new EditText[15];
    private EditText informed;
    private TextView totalView,diffView,statusView,dateView;
    private LinearLayout content,nav;
    private SharedPreferences prefs;
    private final Locale pt=new Locale("pt","BR");
    private final NumberFormat money=NumberFormat.getCurrencyInstance(pt);
    private String selectedDate;
    private boolean restoring=false, formatting=false;
    private int currentTab=0;
    private static final int REQ_EXPORT=501, REQ_IMPORT=502;
    private String pendingExport="";

    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("qid_b006",MODE_PRIVATE);selectedDate=today();buildShell();showTab(0);loadDate();}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    private String dateBR(String key){try{return new SimpleDateFormat("dd/MM/yy",pt).format(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(key));}catch(Exception e){return key;}}
    private GradientDrawable bg(int color,int radius,int stroke,int strokeColor){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke>0)d.setStroke(dp(stroke),strokeColor);return d;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView txt(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private Button button(String s,int color,int fg){Button b=new Button(this);b.setText(s);b.setTextColor(fg);b.setTextSize(14);b.setAllCaps(false);b.setTypeface(null,1);b.setBackground(bg(color,14,0,0));return b;}
    private void buildShell(){
        LinearLayout root=vertical();root.setBackgroundColor(CREAM);
        LinearLayout header=vertical();header.setPadding(dp(16),dp(12),dp(16),dp(12));header.setBackgroundColor(WINE);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.qid_user_logo);logo.setScaleType(ImageView.ScaleType.CENTER_CROP);row.addView(logo,new LinearLayout.LayoutParams(dp(54),dp(54)));
        LinearLayout titles=vertical();titles.setPadding(dp(12),0,0,0);TextView title=txt("QID diário",23,Color.WHITE);title.setTypeface(null,1);titles.addView(title);titles.addView(txt("LOJA B006  •  CONTROLE DE QUEBRAS",10,Color.rgb(248,220,178)));row.addView(titles);header.addView(row);root.addView(header);
        ScrollView scroll=new ScrollView(this);content=vertical();content.setPadding(dp(16),dp(14),dp(16),dp(18));scroll.addView(content,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);nav.setBackgroundColor(Color.WHITE);nav.setElevation(dp(8));root.addView(nav,new LinearLayout.LayoutParams(-1,dp(62)));
        String[] labels={"Início","Conferência","Relatórios","Histórico"};String[] icons={"⌂","＋","▥","▦"};
        for(int i=0;i<4;i++){final int tab=i;TextView t=txt(icons[i]+"\n"+labels[i],11,WINE);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(5),0,0);t.setOnClickListener(v->showTab(tab));nav.addView(t,new LinearLayout.LayoutParams(0,-1,1));}
        setContentView(root);
    }
    private void tabTitle(String s,String sub){TextView t=txt(s,22,WINE_DARK);t.setTypeface(null,1);content.addView(t);TextView d=txt(sub,12,Color.rgb(125,105,90));d.setPadding(0,dp(3),0,dp(14));content.addView(d);}
    private void card(LinearLayout parent,View child){LinearLayout wrap=vertical();wrap.setPadding(dp(15),dp(13),dp(15),dp(13));wrap.setBackground(bg(Color.WHITE,17,1,Color.rgb(235,226,211)));wrap.addView(child);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));parent.addView(wrap,p);}
    private void showTab(int tab){currentTab=tab;content.removeAllViews();for(int i=0;i<nav.getChildCount();i++)((TextView)nav.getChildAt(i)).setTextColor(i==tab?WINE:GOLD);
        if(tab==0)dashboard();else if(tab==1)conference();else if(tab==2)reports();else history();}
    private JSONObject all(){try{return new JSONObject(prefs.getString("history","{}"));}catch(Exception e){return new JSONObject();}}
    private JSONObject record(String key){return all().optJSONObject(key);}
    private long value(JSONObject o,String k){Object v=o==null?null:o.opt(k);if(v==null)return 0;if(v instanceof Number)return ((Number)v).longValue();String s=String.valueOf(v).replaceAll("[^0-9]","");try{return Long.parseLong(s);}catch(Exception e){return 0;}}
    private long[] sectorValues(JSONObject o){long[] a=new long[15];for(int i=0;i<15;i++){Object v=o==null?null:o.opt("s"+i);if(v instanceof Number)a[i]=((Number)v).longValue();else if(v!=null){String s=String.valueOf(v).replaceAll("[^0-9]","");try{a[i]=Long.parseLong(s);}catch(Exception ignored){}}}return a;}
    private long total(long[] a){long t=0;for(long n:a)t+=n;return t;}
    private String fmt(long cents){return money.format(cents/100.0);}
    private void dashboard(){
        tabTitle("Visão geral","Resumo operacional da loja B006");
        JSONObject todayRec=record(today());long[] vals=sectorValues(todayRec);long t=total(vals);int filled=0;long largest=0;String largestName="—";
        for(int i=0;i<15;i++){if(vals[i]>0)filled++;if(vals[i]>largest){largest=vals[i];largestName=sectors[i];}}
        LinearLayout stats=vertical();TextView a=txt("QID DE HOJE",11,Color.GRAY);stats.addView(a);TextView big=txt(fmt(t),30,WINE);big.setTypeface(null,1);stats.addView(big);stats.addView(txt(filled+" de 15 setores com valores",12,Color.GRAY));card(content,stats);
        LinearLayout row=new LinearLayout(this);row.addView(metric("Maior setor",largestName),new LinearLayout.LayoutParams(0,-2,1));row.addView(metric("Valor",fmt(largest)),new LinearLayout.LayoutParams(0,-2,1));card(content,row);
        long month=0;int days=0,correct=0;String ym=today().substring(0,7);JSONObject h=all();Iterator<String> it=h.keys();while(it.hasNext()){String k=it.next();if(k.startsWith(ym)){JSONObject o=h.optJSONObject(k);month+=value(o,"total");days++;if(value(o,"total")==value(o,"informed"))correct++;}}
        LinearLayout monthly=vertical();monthly.addView(txt("ACUMULADO DO MÊS",11,Color.GRAY));TextView m=txt(fmt(month),25,WINE);m.setTypeface(null,1);monthly.addView(m);monthly.addView(txt(days+" dias registrados  •  "+correct+" conferências iguais",12,Color.GRAY));card(content,monthly);
        Button go=button("Abrir conferência de hoje",WINE,Color.WHITE);go.setOnClickListener(v->{selectedDate=today();showTab(1);loadDate();});content.addView(go);
        TextView note=txt("Os dados são armazenados somente neste aparelho. Faça backups periódicos para evitar perda ao trocar ou resetar o celular.",11,Color.rgb(130,112,97));note.setPadding(dp(4),dp(12),dp(4),0);content.addView(note);
    }
    private View metric(String label,String val){LinearLayout l=vertical();l.addView(txt(label.toUpperCase(),10,Color.GRAY));TextView v=txt(val,16,WINE);v.setTypeface(null,1);l.addView(v);return l;}
    private void conference(){
        tabTitle("Conferência diária","Preencha os 15 setores. A soma é atualizada automaticamente.");
        LinearLayout dateRow=new LinearLayout(this);dateRow.setGravity(Gravity.CENTER_VERTICAL);dateView=txt("Data: "+dateBR(selectedDate),14,WINE);dateView.setTypeface(null,1);dateRow.addView(dateView,new LinearLayout.LayoutParams(0,-2,1));
        Button pick=button("Escolher data",Color.rgb(244,235,219),WINE);pick.setOnClickListener(v->pickDate());dateRow.addView(pick);card(content,dateRow);
        LinearLayout list=vertical();list.setPadding(dp(12),dp(4),dp(12),dp(4));list.setBackground(bg(Color.WHITE,16,1,Color.rgb(235,226,211)));
        for(int i=0;i<15;i++){final int idx=i;LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);TextView name=txt(sectors[i],14,INK);line.addView(name,new LinearLayout.LayoutParams(0,dp(48),1));
            EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(15);e.setHint("0,00");e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);e.setPadding(dp(8),0,dp(8),0);e.setTextColor(WINE_DARK);e.setBackground(bg(CREAM,9,1,Color.rgb(229,218,200)));fields[i]=e;line.addView(e,new LinearLayout.LayoutParams(dp(142),dp(42)));
            Button zero=new Button(this);zero.setText("×");zero.setTextSize(17);zero.setTextColor(Color.GRAY);zero.setBackgroundColor(Color.TRANSPARENT);zero.setOnClickListener(v->e.setText(""));line.addView(zero,new LinearLayout.LayoutParams(dp(38),dp(44)));
            list.addView(line);if(i<14){View d=new View(this);d.setBackgroundColor(Color.rgb(241,236,228));list.addView(d,new LinearLayout.LayoutParams(-1,dp(1)));}
            e.addTextChangedListener(currencyWatcher(e,()->{if(!restoring){saveDate();updateTotals();}}));
        }card(content,list);
        LinearLayout sum=vertical();sum.addView(txt("QID TOTAL CALCULADO",11,Color.GRAY));totalView=txt("R$ 0,00",28,WINE);totalView.setTypeface(null,1);sum.addView(totalView);
        sum.addView(txt("Total informado",13,INK));informed=new EditText(this);informed.setSingleLine(true);informed.setTextSize(16);informed.setHint("Digite o total informado");informed.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);informed.setBackground(bg(CREAM,9,1,Color.rgb(229,218,200)));sum.addView(informed,new LinearLayout.LayoutParams(-1,dp(48)));
        diffView=txt("Diferença: —",14,INK);diffView.setPadding(0,dp(8),0,dp(3));sum.addView(diffView);statusView=txt("Informe o total para concluir.",13,Color.GRAY);sum.addView(statusView);card(content,sum);
        informed.addTextChangedListener(currencyWatcher(informed,()->{if(!restoring){saveDate();updateTotals();}}));
        Button copy=button("Copiar mensagem para WhatsApp",WINE,Color.WHITE);copy.setOnClickListener(v->copyMessage());content.addView(copy);
        Button clear=button("Limpar valores desta data",Color.rgb(244,235,219),WINE);clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Limpar conferência?").setMessage("Apagar os valores de "+dateBR(selectedDate)+"?").setNegativeButton("Cancelar",null).setPositiveButton("Apagar",(d,w)->{restoring=true;for(EditText e:fields)e.setText("");informed.setText("");restoring=false;saveDate();updateTotals();}).show());content.addView(clear);
        loadDate();
    }
    private TextWatcher currencyWatcher(EditText field,Runnable changed){return new TextWatcher(){boolean busy=false;public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){}public void afterTextChanged(Editable e){if(busy)return;String digits=e.toString().replaceAll("[^0-9]","");if(!digits.isEmpty()){try{BigDecimal n=new BigDecimal(digits).movePointLeft(2);DecimalFormat df=new DecimalFormat("#,##0.00",new DecimalFormatSymbols(pt));df.setGroupingUsed(true);String f=df.format(n);if(!f.equals(e.toString())){busy=true;field.setText(f);field.setSelection(f.length());busy=false;}}catch(Exception ignored){}}changed.run();}};}
    private long cents(EditText e){String s=e.getText().toString().replaceAll("[^0-9]","");try{return s.isEmpty()?0:Long.parseLong(s);}catch(Exception ex){return 0;}}
    private long currentTotal(){long n=0;for(EditText e:fields)n+=cents(e);return n;}
    private void updateTotals(){long t=currentTotal(),inf=cents(informed);totalView.setText(fmt(t));boolean has=!informed.getText().toString().trim().isEmpty();long diff=inf-t;if(!has){diffView.setText("Diferença: —");statusView.setText("Informe o total para concluir.");statusView.setTextColor(Color.GRAY);}else if(diff==0){diffView.setText("Diferença: R$ 0,00");statusView.setText("✓ CONFERÊNCIA CORRETA");statusView.setTextColor(Color.rgb(25,135,75));}else{diffView.setText("Diferença: "+fmt(Math.abs(diff))+(diff>0?" a mais":" a menos"));statusView.setText("✕ OS VALORES NÃO CONFEREM");statusView.setTextColor(Color.rgb(185,50,45));}}
    private void saveDate(){try{JSONObject h=all(),o=new JSONObject();long[] a=new long[15];for(int i=0;i<15;i++){a[i]=cents(fields[i]);o.put("s"+i,a[i]);}o.put("date",dateBR(selectedDate));o.put("total",total(a));o.put("informed",cents(informed));h.put(selectedDate,o);prefs.edit().putString("history",h.toString()).apply();}catch(Exception ignored){}}
    private void loadDate(){if(fields[0]==null)return;restoring=true;JSONObject o=record(selectedDate);long[] a=sectorValues(o);for(int i=0;i<15;i++)fields[i].setText(a[i]==0?"":plainMoney(a[i]));long inf=value(o,"informed");informed.setText(inf==0?"":plainMoney(inf));if(dateView!=null)dateView.setText("Data: "+dateBR(selectedDate)+(selectedDate.equals(today())?"  •  Hoje":"  •  Histórico editável"));restoring=false;updateTotals();}
    private String plainMoney(long cents){DecimalFormat f=new DecimalFormat("0.00",new DecimalFormatSymbols(pt));return f.format(cents/100.0);}
    private void pickDate(){Calendar c=Calendar.getInstance();try{c.setTime(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(selectedDate));}catch(Exception ignored){}new DatePickerDialog(this,(v,y,m,d)->{selectedDate=String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d);showTab(1);loadDate();},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();}
    private String message(){StringBuilder b=new StringBuilder();b.append("*🗓️Data: ").append(dateBR(selectedDate)).append("*\n*▶️Loja: B006*\n\n⚠️ *QID (Quebra identificada)*\n");for(int i=0;i<15;i++)b.append("☑️ *").append(sectors[i]).append(": ").append(fmt(cents(fields[i]))).append("*\n");b.append("\n▶️ *Qid Total: ").append(fmt(currentTotal())).append("*");return b.toString();}
    private void copyMessage(){if(informed.getText().toString().trim().isEmpty()||cents(informed)!=currentTotal()){new AlertDialog.Builder(this).setMessage("Só é possível copiar quando o total informado for igual ao calculado.").setPositiveButton("OK",null).show();return;}((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("QID diário",message()));new AlertDialog.Builder(this).setMessage("Mensagem copiada com os asteriscos de negrito do WhatsApp.").setPositiveButton("OK",null).show();}
    private void reports(){
        tabTitle("Relatórios","Análise mensal por dia e por setor");
        LinearLayout choose=new LinearLayout(this);Button prev=button("‹",Color.rgb(244,235,219),WINE),next=button("›",Color.rgb(244,235,219),WINE);TextView month=txt(monthName(),16,WINE);month.setGravity(Gravity.CENTER);choose.addView(prev,new LinearLayout.LayoutParams(dp(54),dp(48)));choose.addView(month,new LinearLayout.LayoutParams(0,dp(48),1));choose.addView(next,new LinearLayout.LayoutParams(dp(54),dp(48)));card(content,choose);
        prev.setOnClickListener(v->{shiftMonth(-1);showTab(2);});next.setOnClickListener(v->{shiftMonth(1);showTab(2);});
        String ym=reportMonth;JSONObject h=all();long monthTotal=0;int days=0,ok=0;long[] bySector=new long[15];ArrayList<String> keys=new ArrayList<>();Iterator<String> it=h.keys();while(it.hasNext()){String k=it.next();if(k.startsWith(ym)){keys.add(k);JSONObject o=h.optJSONObject(k);monthTotal+=value(o,"total");days++;if(value(o,"total")==value(o,"informed"))ok++;long[] a=sectorValues(o);for(int i=0;i<15;i++)bySector[i]+=a[i];}}
        Collections.sort(keys);LinearLayout summary=vertical();summary.addView(txt("TOTAL DO MÊS",11,Color.GRAY));TextView amount=txt(fmt(monthTotal),27,WINE);amount.setTypeface(null,1);summary.addView(amount);summary.addView(txt(days+" dias registrados  •  "+ok+" conferidos",12,Color.GRAY));card(content,summary);
        TextView sh=txt("Quebra por setor",17,INK);sh.setTypeface(null,1);content.addView(sh);content.addView(txt("Acumulado no mês selecionado",11,Color.GRAY));
        Integer[] order=new Integer[15];for(int i=0;i<15;i++)order[i]=i;Arrays.sort(order,(a,b)->Long.compare(bySector[b],bySector[a]));long max=bySector[order[0]];
        for(int ix:order){if(bySector[ix]==0)continue;LinearLayout item=vertical();LinearLayout labels=new LinearLayout(this);TextView name=txt(sectors[ix],13,INK);labels.addView(name,new LinearLayout.LayoutParams(0,-2,1));labels.addView(txt(fmt(bySector[ix]),13,WINE));item.addView(labels);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(max==0?0:(int)(bySector[ix]*100/max));bar.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));item.addView(bar,new LinearLayout.LayoutParams(-1,dp(8)));item.setPadding(0,dp(7),0,dp(7));content.addView(item);}
        TextView dh=txt("Movimento diário",17,INK);dh.setTypeface(null,1);dh.setPadding(0,dp(16),0,dp(8));content.addView(dh);
        for(String k:keys){JSONObject o=h.optJSONObject(k);LinearLayout line=new LinearLayout(this);TextView d=txt(dateBR(k),13,INK);line.addView(d,new LinearLayout.LayoutParams(0,dp(40),1));line.addView(txt(fmt(value(o,"total")),13,WINE));line.setGravity(Gravity.CENTER_VERTICAL);line.setOnClickListener(v->{selectedDate=k;showTab(1);loadDate();});content.addView(line);}
        Button pdf=button("Exportar relatório PDF",WINE,Color.WHITE);pdf.setOnClickListener(v->export("pdf"));content.addView(pdf);Button excel=button("Exportar Excel (.xlsx)",Color.rgb(244,235,219),WINE);excel.setOnClickListener(v->export("xlsx"));content.addView(excel);
    }
    private String reportMonth=new SimpleDateFormat("yyyy-MM",Locale.US).format(new Date());
    private String monthName(){try{Date d=new SimpleDateFormat("yyyy-MM",Locale.US).parse(reportMonth);return new SimpleDateFormat("MMMM 'de' yyyy",pt).format(d);}catch(Exception e){return reportMonth;}}
    private void shiftMonth(int n){try{Calendar c=Calendar.getInstance();c.setTime(new SimpleDateFormat("yyyy-MM",Locale.US).parse(reportMonth));c.add(Calendar.MONTH,n);reportMonth=new SimpleDateFormat("yyyy-MM",Locale.US).format(c.getTime());}catch(Exception ignored){}}
    private void history(){
        tabTitle("Histórico","Escolha uma data para consultar ou corrigir uma conferência.");
        Button pick=button("Abrir calendário",WINE,Color.WHITE);pick.setOnClickListener(v->pickDate());content.addView(pick);
        JSONObject h=all();ArrayList<String> keys=new ArrayList<>();Iterator<String> it=h.keys();while(it.hasNext())keys.add(it.next());Collections.sort(keys,Collections.reverseOrder());
        if(keys.isEmpty()){content.addView(txt("Nenhuma conferência salva ainda.",14,Color.GRAY));return;}
        for(String k:keys){JSONObject o=h.optJSONObject(k);LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);LinearLayout left=vertical();left.addView(txt(dateBR(k),14,INK));left.addView(txt(fmt(value(o,"total")),16,WINE));line.addView(left,new LinearLayout.LayoutParams(0,-2,1));TextView status=txt(value(o,"total")==value(o,"informed")?"✓ Correto":"Verificar",12,value(o,"total")==value(o,"informed")?Color.rgb(25,135,75):Color.rgb(185,80,45));line.addView(status);line.setPadding(dp(12),dp(10),dp(12),dp(10));line.setBackground(bg(Color.WHITE,12,1,Color.rgb(235,226,211)));line.setOnClickListener(v->{selectedDate=k;showTab(1);loadDate();});LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));content.addView(line,p);}
        Button backup=button("Fazer backup dos dados",Color.rgb(244,235,219),WINE);backup.setOnClickListener(v->chooseExport("json"));content.addView(backup);Button restore=button("Restaurar backup",Color.rgb(244,235,219),WINE);restore.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),REQ_IMPORT));content.addView(restore);
    }
    private void export(String type){pendingExport=type;String name="QID_B006_"+reportMonth+(type.equals("pdf")?".pdf":".xlsx");Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(type.equals("pdf")?"application/pdf":"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").putExtra(Intent.EXTRA_TITLE,name).addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,REQ_EXPORT);}
    private void chooseExport(String type){pendingExport=type;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"Backup_QID_B006.json").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,REQ_EXPORT);}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null)return;try{if(req==REQ_EXPORT){OutputStream out=getContentResolver().openOutputStream(data.getData());if(out==null)return;if(pendingExport.equals("pdf"))writePdf(out);else if(pendingExport.equals("xlsx"))writeXlsx(out);else out.write(all().toString(2).getBytes("UTF-8"));out.close();new AlertDialog.Builder(this).setMessage("Arquivo exportado com sucesso.").setPositiveButton("OK",null).show();}else if(req==REQ_IMPORT){InputStream in=getContentResolver().openInputStream(data.getData());ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0)b.write(buf,0,n);in.close();JSONObject backup=new JSONObject(b.toString("UTF-8"));prefs.edit().putString("history",backup.toString()).apply();showTab(3);new AlertDialog.Builder(this).setMessage("Backup restaurado.").setPositiveButton("OK",null).show();}}catch(Exception e){new AlertDialog.Builder(this).setMessage("Não foi possível processar o arquivo: "+e.getMessage()).setPositiveButton("OK",null).show();}}
    private void writePdf(OutputStream out)throws Exception{android.graphics.pdf.PdfDocument pdf=new android.graphics.pdf.PdfDocument();android.graphics.Paint p=new android.graphics.Paint(3);android.graphics.pdf.PdfDocument.PageInfo info=new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,1).create();android.graphics.pdf.PdfDocument.Page page=pdf.startPage(info);Canvas c=page.getCanvas();p.setColor(WINE);p.setTextSize(22);p.setTypeface(Typeface.create("sans-serif",1));c.drawText("QID diário • Loja B006",36,48,p);p.setTextSize(13);p.setColor(INK);c.drawText("Relatório mensal: "+monthName(),36,76,p);int y=112;JSONObject h=all();ArrayList<String> keys=new ArrayList<>();Iterator<String> it=h.keys();while(it.hasNext()){String k=it.next();if(k.startsWith(reportMonth))keys.add(k);}Collections.sort(keys);long sum=0;for(String k:keys){JSONObject o=h.optJSONObject(k);String line=dateBR(k)+"     "+fmt(value(o,"total"))+"     "+(value(o,"total")==value(o,"informed")?"CONFERIDO":"DIVERGÊNCIA");c.drawText(line,36,y,p);y+=22;sum+=value(o,"total");if(y>790)break;}p.setTypeface(Typeface.create("sans-serif",1));c.drawText("Total do mês: "+fmt(sum),36,810,p);pdf.finishPage(page);pdf.writeTo(out);pdf.close();}
    private void writeXlsx(OutputStream output)throws Exception {
        JSONObject history=all();ArrayList<String> keys=new ArrayList<>();Iterator<String> it=history.keys();
        while(it.hasNext()){String k=it.next();if(k.startsWith(reportMonth))keys.add(k);}Collections.sort(keys);
        long monthTotal=0,informedTotal=0;long[] sectorTotals=new long[15];int correct=0,divergences=0,pending=0;
        for(String k:keys){JSONObject o=history.optJSONObject(k);long[] a=sectorValues(o);long t=total(a),inf=value(o,"informed");monthTotal+=t;informedTotal+=inf;for(int i=0;i<15;i++)sectorTotals[i]+=a[i];if(inf<=0)pending++;else if(inf==t)correct++;else divergences++;}
        String previousMonth=reportMonth;try{Calendar pc=Calendar.getInstance();pc.setTime(new SimpleDateFormat("yyyy-MM",Locale.US).parse(reportMonth));pc.add(Calendar.MONTH,-1);previousMonth=new SimpleDateFormat("yyyy-MM",Locale.US).format(pc.getTime());}catch(Exception ignored){}
        long previousTotal=0;Iterator<String> pit=history.keys();while(pit.hasNext()){String k=pit.next();if(k.startsWith(previousMonth))previousTotal+=value(history.optJSONObject(k),"total");}
        String mood=previousTotal==0?"😐":(monthTotal<=previousTotal*0.90?"🙂":(monthTotal>=previousTotal*1.10?"😟":"😐"));
        String moodText=previousTotal==0?"SEM COMPARATIVO":(mood.equals("🙂")?"QID REDUZIU":(mood.equals("😟")?"QID AUMENTOU":"QID ESTÁVEL"));
        long diff=informedTotal-monthTotal;long average=keys.isEmpty()?0:monthTotal/keys.size();
        Integer[] order=new Integer[15];for(int i=0;i<15;i++)order[i]=i;Arrays.sort(order,(x,y)->Long.compare(sectorTotals[y],sectorTotals[x]));

        ZipOutputStream z=new ZipOutputStream(output);
        put(z,"[Content_Types].xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/><Override PartName=\"/xl/drawings/drawing1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.drawing+xml\"/><Override PartName=\"/xl/charts/chart1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.drawingml.chart+xml\"/><Override PartName=\"/xl/charts/chart2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.drawingml.chart+xml\"/><Override PartName=\"/xl/charts/chart3.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.drawingml.chart+xml\"/></Types>");
        put(z,"_rels/.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
        put(z,"xl/workbook.xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><bookViews><workbookView/></bookViews><sheets><sheet name=\"Dashboard QID\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Detalhamento\" sheetId=\"2\" r:id=\"rId2\"/></sheets><calcPr calcId=\"191029\" fullCalcOnLoad=\"1\"/></workbook>");
        put(z,"xl/_rels/workbook.xml.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/><Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
        put(z,"xl/styles.xml",stylesXml());

        StringBuilder s=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheetViews><sheetView showGridLines=\"0\" workbookViewId=\"0\"><pane ySplit=\"2\" topLeftCell=\"A3\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><sheetFormatPr defaultRowHeight=\"23\"/><cols>");
        int[] widths={17,17,18,18,18,18,18,18,18,18,18,18,18,18,18,3,20,18,14,14,18,18};
        for(int i=0;i<widths.length;i++){s.append("<col min=\"").append(i+1).append("\" max=\"").append(i+1).append("\" width=\"").append(widths[i]).append("\" customWidth=\"1\"");if(i>=16)s.append(" hidden=\"1\"");s.append("/>");}
        s.append("</cols><sheetData>");
        String[] v;int[] st;
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,"QID DIÁRIO",1);xcell(v,st,2,"PAINEL DE CONTROLE  •  QUEBRA IDENTIFICADA  •  LOJA B006",1);summaryRow(s,1,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,"LOJA B006",3);xcell(v,st,2,"PERÍODO: "+monthName().toUpperCase(pt)+"     |     ATUALIZADO EM "+new SimpleDateFormat("dd/MM/yyyy HH:mm",pt).format(new Date()),2);summaryRow(s,2,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,"PERÍODO",3);xcell(v,st,2,"QID TOTAL",3);xcell(v,st,5,"MÉDIA DIÁRIA",3);xcell(v,st,7,"TOTAL INFORMADO",3);xcell(v,st,10,"DIFERENÇA",3);xcell(v,st,12,"DIAS",3);summaryRow(s,4,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,monthName(),3);xcell(v,st,2,Long.toString(monthTotal),7);xcell(v,st,5,Long.toString(average),7);xcell(v,st,7,Long.toString(informedTotal),8);xcell(v,st,10,Long.toString(Math.abs(diff)),diff==0?8:9);xcell(v,st,12,Integer.toString(keys.size()),5);summaryRow(s,5,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,"SITUAÇÃO DA QID",3);summaryRow(s,7,v,st);v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,mood,1);summaryRow(s,8,v,st);v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,moodText,2);summaryRow(s,9,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,"CONFERÊNCIAS",3);summaryRow(s,11,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,correct+" CORRETAS",11);summaryRow(s,12,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,divergences+" DIVERGENTES",12);summaryRow(s,13,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,0,pending+" PENDENTES",5);summaryRow(s,14,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,2,"EVOLUÇÃO DIÁRIA DA QID",3);summaryRow(s,7,v,st);
        v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,2,"QUEBRA POR SETOR",3);xcell(v,st,9,"QID X TOTAL INFORMADO",3);summaryRow(s,23,v,st);

        for(int pos=0;pos<15;pos++){int ix=order[pos];v=blankXlsxRow();st=blankXlsxStyles();xcell(v,st,16,sectors[ix],5);xcell(v,st,17,Long.toString(sectorTotals[ix]),6);summaryRow(s,3+pos,v,st);}
        for(int i=0;i<31;i++){v=blankXlsxRow();st=blankXlsxStyles();if(i<keys.size()){String k=keys.get(i);JSONObject o=history.optJSONObject(k);long t=value(o,"total"),inf=value(o,"informed");xcell(v,st,19,dateBR(k),5);xcell(v,st,20,Long.toString(t),6);xcell(v,st,21,Long.toString(inf),6);}summaryRow(s,3+i,v,st);}
        s.append("</sheetData><mergeCells count=\"26\"><mergeCell ref=\"A1:B1\"/><mergeCell ref=\"C1:O1\"/><mergeCell ref=\"A2:B2\"/><mergeCell ref=\"C2:O2\"/><mergeCell ref=\"A4:B4\"/><mergeCell ref=\"C4:E4\"/><mergeCell ref=\"F4:G4\"/><mergeCell ref=\"H4:J4\"/><mergeCell ref=\"K4:L4\"/><mergeCell ref=\"M4:O4\"/><mergeCell ref=\"A5:B5\"/><mergeCell ref=\"C5:E5\"/><mergeCell ref=\"F5:G5\"/><mergeCell ref=\"H5:J5\"/><mergeCell ref=\"K5:L5\"/><mergeCell ref=\"M5:O5\"/><mergeCell ref=\"A7:B7\"/><mergeCell ref=\"A8:B8\"/><mergeCell ref=\"A9:B9\"/><mergeCell ref=\"A11:B11\"/><mergeCell ref=\"A12:B12\"/><mergeCell ref=\"A13:B13\"/><mergeCell ref=\"A14:B14\"/><mergeCell ref=\"C7:O7\"/><mergeCell ref=\"C23:I23\"/><mergeCell ref=\"J23:O23\"/></mergeCells><pageMargins left=\"0.25\" right=\"0.25\" top=\"0.4\" bottom=\"0.4\" header=\"0.2\" footer=\"0.2\"/><drawing r:id=\"rId1\"/></worksheet>");
        put(z,"xl/worksheets/sheet1.xml",s.toString());
        put(z,"xl/worksheets/_rels/sheet1.xml.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing\" Target=\"../drawings/drawing1.xml\"/></Relationships>");
        put(z,"xl/drawings/drawing1.xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><xdr:wsDr xmlns:xdr=\"http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing\" xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" xmlns:c=\"http://schemas.openxmlformats.org/drawingml/2006/chart\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"+anchorChart(2,7,15,22,1,"Evolução diária da QID")+anchorChart(2,23,9,42,2,"Quebra por setor")+anchorChart(9,23,15,42,3,"QID x Total informado")+"</xdr:wsDr>");
        put(z,"xl/drawings/_rels/drawing1.xml.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart\" Target=\"../charts/chart1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart\" Target=\"../charts/chart2.xml\"/><Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart\" Target=\"../charts/chart3.xml\"/></Relationships>");
        String chartStart="<?xml version=\"1.0\" encoding=\"UTF-8\"?><c:chartSpace xmlns:c=\"http://schemas.openxmlformats.org/drawingml/2006/chart\"><c:chart><c:plotArea><c:layout/>";
        String chartEnd="</c:plotArea><c:legend><c:legendPos val=\"b\"/></c:legend><c:plotVisOnly val=\"1\"/><c:dispBlanksAs val=\"zero\"/></c:chart></c:chartSpace>";
        String line=chartStart+"<c:lineChart><c:grouping val=\"standard\"/><c:ser><c:idx val=\"0\"/><c:order val=\"0\"/><c:tx><c:v>QID total</c:v></c:tx><c:marker><c:symbol val=\"circle\"/><c:size val=\"5\"/></c:marker><c:cat><c:strRef><c:f>'Dashboard QID'!$T$3:$T$33</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>'Dashboard QID'!$U$3:$U$33</c:f></c:numRef></c:val></c:ser><c:axId val=\"100\"/><c:axId val=\"200\"/></c:lineChart><c:catAx><c:axId val=\"100\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling><c:delete val=\"0\"/><c:axPos val=\"b\"/><c:crossAx val=\"200\"/></c:catAx><c:valAx><c:axId val=\"200\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling><c:delete val=\"0\"/><c:axPos val=\"l\"/><c:crossAx val=\"100\"/><c:crosses val=\"autoZero\"/></c:valAx>"+chartEnd;
        put(z,"xl/charts/chart1.xml",line);
        String bar=chartStart+"<c:barChart><c:barDir val=\"bar\"/><c:grouping val=\"clustered\"/><c:ser><c:idx val=\"0\"/><c:order val=\"0\"/><c:tx><c:v>QID por setor</c:v></c:tx><c:cat><c:strRef><c:f>'Dashboard QID'!$Q$3:$Q$17</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>'Dashboard QID'!$R$3:$R$17</c:f></c:numRef></c:val></c:ser><c:axId val=\"300\"/><c:axId val=\"400\"/></c:barChart><c:catAx><c:axId val=\"300\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling><c:delete val=\"0\"/><c:axPos val=\"l\"/><c:crossAx val=\"400\"/></c:catAx><c:valAx><c:axId val=\"400\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling><c:delete val=\"0\"/><c:axPos val=\"b\"/><c:crossAx val=\"300\"/></c:valAx>"+chartEnd;
        put(z,"xl/charts/chart2.xml",bar);
        String daily=chartStart+"<c:barChart><c:barDir val=\"col\"/><c:grouping val=\"clustered\"/><c:ser><c:idx val=\"0\"/><c:order val=\"0\"/><c:tx><c:v>QID</c:v></c:tx><c:cat><c:strRef><c:f>'Dashboard QID'!$T$3:$T$33</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>'Dashboard QID'!$U$3:$U$33</c:f></c:numRef></c:val></c:ser><c:ser><c:idx val=\"1\"/><c:order val=\"1\"/><c:tx><c:v>Informado</c:v></c:tx><c:cat><c:strRef><c:f>'Dashboard QID'!$T$3:$T$33</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>'Dashboard QID'!$V$3:$V$33</c:f></c:numRef></c:val></c:ser><c:axId val=\"500\"/><c:axId val=\"600\"/></c:barChart><c:catAx><c:axId val=\"500\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling><c:delete val=\"0\"/><c:axPos val=\"b\"/><c:crossAx val=\"600\"/></c:catAx><c:valAx><c:axId val=\"600\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling><c:delete val=\"0\"/><c:axPos val=\"l\"/><c:crossAx val=\"500\"/></c:valAx>"+chartEnd;
        put(z,"xl/charts/chart3.xml",daily);

        StringBuilder detail=new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetViews><sheetView showGridLines=\"0\" workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><sheetFormatPr defaultRowHeight=\"20\"/><cols>");
        for(int i=1;i<=21;i++){int width=(i==1?14:(i==2?10:(i>=18?18:16)));detail.append("<col min=\"").append(i).append("\" max=\"").append(i).append("\" width=\"").append(width).append("\" customWidth=\"1\"/>");}
        detail.append("</cols><sheetData>");String[] headers=new String[21];headers[0]="Data";headers[1]="Loja";for(int i=0;i<15;i++)headers[i+2]=sectors[i];headers[17]="QID Total";headers[18]="Total informado";headers[19]="Diferença";headers[20]="Status";int[] hs=new int[21];Arrays.fill(hs,4);summaryRow(detail,1,headers,hs);
        int dr=2;for(String k:keys){JSONObject o=history.optJSONObject(k);long[] vals=sectorValues(o);long t=total(vals),inf=value(o,"informed"),df=inf-t;String[] cells=new String[21];cells[0]=dateBR(k);cells[1]="B006";for(int i=0;i<15;i++)cells[i+2]=Long.toString(vals[i]);cells[17]=Long.toString(t);cells[18]=Long.toString(inf);cells[19]=Long.toString(Math.abs(df));cells[20]=inf<=0?"PENDENTE":(df==0?"CORRETO":"DIVERGÊNCIA");int[] ss=new int[21];ss[0]=5;ss[1]=5;for(int i=2;i<20;i++)ss[i]=6;ss[20]=inf>0&&df==0?11:12;summaryRow(detail,dr++,cells,ss);}
        detail.append("</sheetData><autoFilter ref=\"A1:U").append(Math.max(1,dr-1)).append("\"/><pageMargins left=\"0.25\" right=\"0.25\" top=\"0.5\" bottom=\"0.5\" header=\"0.2\" footer=\"0.2\"/></worksheet>");put(z,"xl/worksheets/sheet2.xml",detail.toString());z.finish();
    }
    private String[] blankXlsxRow(){String[] a=new String[22];Arrays.fill(a,"");return a;}
    private int[] blankXlsxStyles(){return new int[22];}
    private void xcell(String[] values,int[] styles,int col,String value,int style){values[col]=value;styles[col]=style;}
    private String anchorChart(int fromCol,int fromRow,int toCol,int toRow,int rel,String name){
        return "<xdr:twoCellAnchor><xdr:from><xdr:col>"+fromCol+"</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>"+fromRow+"</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from><xdr:to><xdr:col>"+toCol+"</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>"+toRow+"</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to><xdr:graphicFrame macro=\"\"><xdr:nvGraphicFramePr><xdr:cNvPr id=\""+(rel+1)+"\" name=\""+xml(name)+"\"/><xdr:cNvGraphicFramePr/></xdr:nvGraphicFramePr><xdr:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/></xdr:xfrm><a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/chart\"><c:chart r:id=\"rId"+rel+"\"/></a:graphicData></a:graphic></xdr:graphicFrame><xdr:clientData/></xdr:twoCellAnchor>";
    }
    private String stylesXml(){
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"+
        "<numFmts count=\"2\"><numFmt numFmtId=\"164\" formatCode=\"&quot;R$&quot; #,##0.00\"/><numFmt numFmtId=\"165\" formatCode=\"0.0%\"/></numFmts>"+
        "<fonts count=\"4\"><font><sz val=\"10\"/><color rgb=\"FF243247\"/><name val=\"Aptos\"/></font><font><b/><sz val=\"19\"/><color rgb=\"FFFFFFFF\"/><name val=\"Aptos Display\"/></font><font><sz val=\"10\"/><color rgb=\"FF243247\"/><name val=\"Aptos\"/></font><font><b/><sz val=\"10\"/><color rgb=\"FFFFFFFF\"/><name val=\"Aptos\"/></font></fonts>"+
        "<fills count=\"7\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF203B8F\"/><bgColor indexed=\"64\"/></patternFill></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFEAF1FC\"/><bgColor indexed=\"64\"/></patternFill></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF5F7FA\"/><bgColor indexed=\"64\"/></patternFill></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE5F3E8\"/><bgColor indexed=\"64\"/></patternFill></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFCE9E9\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"+
        "<borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border><border><left style=\"thin\"><color rgb=\"FFD6DFEA\"/></left><right style=\"thin\"><color rgb=\"FFD6DFEA\"/></right><top style=\"thin\"><color rgb=\"FFD6DFEA\"/></top><bottom style=\"thin\"><color rgb=\"FFD6DFEA\"/></bottom><diagonal/></border></borders>"+
        "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"+
        "<cellXfs count=\"13\">"+
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"+
        "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"3\" borderId=\"0\" xfId=\"0\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"0\" fontId=\"3\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"0\" fontId=\"3\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyAlignment=\"1\"><alignment vertical=\"center\" wrapText=\"1\"/></xf>"+
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\"/>"+
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"5\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"6\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\"/>"+
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"5\" borderId=\"1\" xfId=\"0\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"+
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"6\" borderId=\"1\" xfId=\"0\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"+
        "</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>";
    }
    private void summaryRow(StringBuilder s,int row,String[] values,int[] styles){
        s.append("<row r=\"").append(row).append("\" customHeight=\"1\" ht=\"").append(row==1?34:(row==2?24:22)).append("\">");
        for(int i=0;i<values.length;i++){
            String col=excelCol(i+1),v=values[i]==null?"":values[i];int style=i<styles.length?styles[i]:0;
            boolean numeric=(style==6||style==7||style==8||style==9||style==10)&&v.matches("-?[0-9]+([.][0-9]+)?([Ee][-+]?[0-9]+)?");
            s.append("<c r=\"").append(col).append(row).append("\" s=\"").append(style).append("\"");
            if(!numeric)s.append(" t=\"inlineStr\"");
            s.append(">");
            if(numeric){double number=Double.parseDouble(v);if(style==6||style==7||style==8||style==9)number=number/100.0;s.append("<v>").append(Double.toString(number)).append("</v>");}
            else s.append("<is><t>").append(xml(v)).append("</t></is>");
            s.append("</c>");
        }
        s.append("</row>");
    }
    private String excelCol(int n){String col="";while(n>0){int rem=(n-1)%26;col=(char)('A'+rem)+col;n=(n-1)/26;}return col;}
    private String xml(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
    private void put(ZipOutputStream z,String name,String value)throws Exception{z.putNextEntry(new ZipEntry(name));z.write(value.getBytes("UTF-8"));z.closeEntry();}
}
