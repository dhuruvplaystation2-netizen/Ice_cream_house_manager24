package com.icecreamhouse.manager;

import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.drawable.GradientDrawable;
import android.app.job.JobParameters;
import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.*;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import androidx.documentfile.provider.DocumentFile;
import net.openid.appauth.AuthorizationService;
import net.openid.appauth.AuthorizationServiceConfiguration;
import net.openid.appauth.AuthorizationRequest;
import net.openid.appauth.AuthorizationResponse;
import net.openid.appauth.AuthorizationException;
import net.openid.appauth.TokenRequest;
import net.openid.appauth.TokenResponse;
import net.openid.appauth.ResponseTypeValues;
import android.app.PendingIntent;
import java.security.MessageDigest;
import java.security.SecureRandom;
import android.util.Base64;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

import org.json.*;
import java.io.*;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int PICK_IMAGE=10, PICK_DRIVE=11, PICK_SYNC_FILE=12, REQUEST_BT=20, REQUEST_DRIVE_AUTH=30, REQUEST_DRIVE_CANCEL=31;
    final int pink=Color.rgb(247,168,196), pista=Color.rgb(191,227,192), blue=Color.rgb(185,230,242), yellow=Color.rgb(255,231,154), cream=Color.rgb(255,253,248), text=Color.rgb(59,59,59);
    LinearLayout root, content; DB db; ArrayList<CartLine> cart=new ArrayList<>(); Item pendingImageItem; Uri driveTree; String driveAccessToken, driveRefreshToken; long driveTokenExpiresAt; AuthorizationService driveAuthService; Runnable afterDriveAuth; final ArrayList<String> driveFolderIds=new ArrayList<>(), driveFolderNames=new ArrayList<>(); String selectedPrinter; String currentPageTitle=""; ArrayDeque<String> pageHistory=new ArrayDeque<>(); boolean navigatingBack=false;
    final String SYNC_FILE="icecreamhouse_sync.json";

    @Override public void onCreate(Bundle b){super.onCreate(b); db=new DB(this); String ds=getPreferences(0).getString("drive",""); if(!ds.isEmpty()) driveTree=Uri.parse(ds); driveAccessToken=getPreferences(0).getString("driveAccessToken", null); driveRefreshToken=getPreferences(0).getString("driveRefreshToken", null); driveTokenExpiresAt=getPreferences(0).getLong("driveTokenExpiresAt", 0L); selectedPrinter=getPreferences(0).getString("printer",null); home(); if(getIntent()!=null&&(getIntent().hasExtra("drive_auth_cancel")||AuthorizationResponse.fromIntent(getIntent())!=null||AuthorizationException.fromIntent(getIntent())!=null)) handleDriveAuthorizationResult(getIntent());}
    TextView tv(String s,int sp){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(text);t.setPadding(12,7,12,7);t.setIncludeFontPadding(true);return t;}
    Button plainBtn(String s){Button b=new Button(this);b.setText(s);b.setTextSize(16);b.setTextColor(text);b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(true);b.setPadding(4,0,4,0);b.setBackgroundColor(Color.TRANSPARENT);return b;}
    GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(28);return g;}
    GradientDrawable premiumBg(int fill){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(24);g.setStroke(1,Color.rgb(225,225,225));return g;}
    GradientDrawable accentBg(int fill,int accent){GradientDrawable g=premiumBg(fill);g.setStroke(2,accent);return g;}
    Button btn(String s,int c){Button b=new Button(this);b.setText(s);b.setTextSize(14);b.setTextColor(text);b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(true);b.setPadding(10,6,10,6);b.setBackground(bg(c));return b;}
    Button premiumBtn(String s,int accent){Button b=new Button(this);b.setText(s);b.setTextSize(14);b.setTextColor(text);b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(true);b.setPadding(12,5,12,5);b.setBackground(accentBg(Color.WHITE,accent));return b;}
    TextView sectionTitle(String s){TextView t=tv(s,13);t.setTextColor(Color.rgb(105,105,105));t.setTypeface(null,1);t.setPadding(6,16,6,7);return t;}
    void base(String title){if(!navigatingBack && !currentPageTitle.isEmpty() && !currentPageTitle.equals(title)) pageHistory.push(currentPageTitle); currentPageTitle=title; root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(14,12,14,10);root.setBackgroundColor(cream);LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);h.setPadding(10,6,6,6);int[] hc={pink,pista,blue,yellow};h.setBackground(bg(hc[Math.abs(title.hashCode())%hc.length]));TextView t=tv("🍦  "+title,23);t.setTypeface(null,1);h.addView(t,new LinearLayout.LayoutParams(0,-2,1));Button home=btn("⌂",pink);home.setTextSize(22);home.setContentDescription("Home");home.setOnClickListener(v->home());LinearLayout.LayoutParams homeLp=new LinearLayout.LayoutParams(48,48);homeLp.setMargins(0,0,18,0);h.addView(home,homeLp);root.addView(h);ScrollView sc=new ScrollView(this);content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(0,6,0,28);sc.addView(content);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);}
    String shopName(){String s=getPreferences(0).getString("shopName", "ICE CREAM HOUSE");return s.trim().isEmpty()?"ICE CREAM HOUSE":s.trim();}
    String shopContact(){return getPreferences(0).getString("shopContact", "").trim();}
    String shopGst(){return getPreferences(0).getString("shopGst", "").trim();}
    String shopAddress(){return getPreferences(0).getString("shopAddress", "").trim();}
    String billFooter(){String f=getPreferences(0).getString("billFooter", "Thank you! Visit Again!").trim();return f.isEmpty()?"Thank you! Visit Again!":f;}
    String billHeader(){StringBuilder h=new StringBuilder();h.append(shopName()).append("\n");if(!shopAddress().isEmpty())h.append(shopAddress()).append("\n");if(!shopContact().isEmpty())h.append("Contact: ").append(shopContact()).append("\n");if(!shopGst().isEmpty())h.append("GSTIN: ").append(shopGst()).append("\n");return h.toString();}

    void home(){pageHistory.clear();currentPageTitle="";navigatingBack=false;base(shopName());
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(18,16,18,16);hero.setBackground(premiumBg(Color.WHITE));
        TextView brand=tv("ICE CREAM HOUSE",24);brand.setTypeface(null,1);brand.setTextColor(Color.rgb(45,45,55));hero.addView(brand);
        TextView sub=tv("Billing  •  Menu  •  Reports",14);sub.setTextColor(Color.rgb(105,105,115));hero.addView(sub);
        TextView hint=tv("Fast billing, simple management, complete control",12);hint.setTextColor(Color.rgb(145,145,150));hero.addView(hint);
        content.addView(hero,new LinearLayout.LayoutParams(-1,-2));
        addHome("🧾","NEW BILL","Create and complete an order",pink,v->billing());
        addHome("📄","SAVED BILLS","View, reprint or share saved bills",pista,v->savedBills());
        addHome("📦","MENU & ITEMS","Add, edit, delete, hide or restore items",blue,v->menuPage());
        addHome("📊","SALES & REPORTS","Hourly, daily, weekly, monthly and custom",yellow,v->reports());
        addHome("💰","EXPENSES","Track shop expenses + period summaries",pink,v->expenses());
        addHome("📈","BUSINESS","Profit/loss, growth and top sellers",yellow,v->businessPage());
        addHome("🖨️","PRINTER","Bluetooth thermal printer",pista,v->printerPage());
        addHome("☁️","GOOGLE DRIVE","Sync and backup shop data",blue,v->drivePage());
        addHome("⚙️","SETTINGS","Shop details and data",pink,v->settingsPage());
        content.addView(tv("Cloud sync  •  Offline billing supported  •  One device writes at a time",12));
    }
    void addHome(String icon,String titleText,String subText,int accent,View.OnClickListener l){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(0,0,14,0);card.setBackground(premiumBg(Color.WHITE));card.setClickable(true);card.setFocusable(true);card.setOnClickListener(l);
        TextView stripe=tv("",1);stripe.setBackground(bg(accent));card.addView(stripe,new LinearLayout.LayoutParams(7,-1));
        TextView iconView=tv(icon,25);iconView.setGravity(Gravity.CENTER);card.addView(iconView,new LinearLayout.LayoutParams(54,-1));
        LinearLayout words=new LinearLayout(this);words.setOrientation(LinearLayout.VERTICAL);words.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=tv(titleText,17);title.setTypeface(null,1);title.setTextColor(Color.rgb(45,45,55));
        TextView sub=tv(subText,12);sub.setTextColor(Color.rgb(120,120,125));
        words.addView(title);words.addView(sub);card.addView(words,new LinearLayout.LayoutParams(0,-1,1));
        TextView arrow=tv("›",28);arrow.setTextColor(Color.rgb(150,150,155));arrow.setGravity(Gravity.CENTER);card.addView(arrow,new LinearLayout.LayoutParams(32,-1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,78);lp.setMargins(0,6,0,2);content.addView(card,lp);
    }

    void billing(){
        cart.clear(); showBillCategoryPage();
    }
    String categoryIcon(String c){String x=c.toLowerCase(Locale.US);if(x.contains("shake")||x.contains("drink"))return "🥤";if(x.contains("top"))return "🍫";if(x.contains("cake")||x.contains("dessert"))return "🍰";if(x.contains("sundae"))return "🍨";if(x.contains("ice"))return "🍦";return "🍧";}
    void showBillCategoryPage(){
        base("NEW BILL • CATEGORIES");
        TextView total=tv("Current cart: ₹"+money(cartTotal())+"  •  "+cartQty()+" item(s)",20);total.setTypeface(null,1);content.addView(total);
        TextView info=tv("Select a category. Your cart stays saved while you move between categories.",14);info.setTextColor(Color.rgb(110,110,115));info.setPadding(6,4,6,12);content.addView(info);
        for(String c:db.categories()){
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(12,12,12,12);card.setBackground(premiumBg(Color.WHITE));
            TextView ic=tv(categoryIcon(c),30);ic.setGravity(Gravity.CENTER);card.addView(ic,new LinearLayout.LayoutParams(58,-2));
            LinearLayout words=new LinearLayout(this);words.setOrientation(LinearLayout.VERTICAL);words.setGravity(Gravity.CENTER_VERTICAL);
            TextView n=tv(c,18);n.setTypeface(null,1);n.setMaxLines(3);n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextView sub=tv(db.items(true,c).size()+" available items",13);sub.setTextColor(Color.rgb(115,115,120));
            words.addView(n,new LinearLayout.LayoutParams(-1,-2));words.addView(sub,new LinearLayout.LayoutParams(-1,-2));card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
            TextView ar=tv("›",32);ar.setGravity(Gravity.CENTER);card.addView(ar,new LinearLayout.LayoutParams(40,60));card.setOnClickListener(v->billCategoryItems(c));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,5,0,3);content.addView(card,lp);
        }
        if(!cart.isEmpty()){Button checkout=btn("CHECKOUT →  •  ₹"+money(cartTotal()),pink);checkout.setOnClickListener(v->checkoutPage());content.addView(checkout,new LinearLayout.LayoutParams(-1,60));}
    }
    void billCategoryItems(String cat){
        base(categoryIcon(cat)+"  "+cat);
        Button back=plainBtn("← Back to Categories");back.setTextSize(14);back.setOnClickListener(v->{navigatingBack=true;try{showBillCategoryPage();}finally{navigatingBack=false;}});content.addView(back,new LinearLayout.LayoutParams(-1,48));
        TextView cartSummary=tv("Cart: ₹"+money(cartTotal())+"  •  "+cartQty()+" item(s)",18);cartSummary.setTypeface(null,1);content.addView(cartSummary);
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);content.addView(list);
        ArrayList<Item> items=db.items(true,cat);
        for(Item i:items){
            LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(10,10,10,10);r.setBackground(premiumBg(Color.WHITE));
            LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);info.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=tv(i.name,16);name.setTypeface(null,1);name.setMaxLines(3);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextView price=tv("₹"+money(i.price),14);price.setTextColor(Color.rgb(100,100,105));info.addView(name,new LinearLayout.LayoutParams(-1,-2));info.addView(price,new LinearLayout.LayoutParams(-1,-2));r.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            TextView minus=qtyButton("−",pista);minus.setTextSize(30);minus.setMinWidth(64);minus.setMinHeight(64);minus.setOnClickListener(v->{changeQty(i,-1);billCategoryItems(cat);});r.addView(minus,new LinearLayout.LayoutParams(68,68));
            TextView q=tv(""+qtyFor(i),21);q.setGravity(Gravity.CENTER);q.setTypeface(null,1);q.setTextColor(Color.rgb(35,35,45));r.addView(q,new LinearLayout.LayoutParams(48,68));
            TextView plus=qtyButton("+",pink);plus.setTextSize(30);plus.setMinWidth(64);plus.setMinHeight(64);plus.setOnClickListener(v->{changeQty(i,1);billCategoryItems(cat);});r.addView(plus,new LinearLayout.LayoutParams(68,68));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,4,0,4);list.addView(r,lp);
        }
        if(items.isEmpty())list.addView(tv("No active items in this category.",16));
        if(!cart.isEmpty()){Button checkout=btn("CHECKOUT →  •  ₹"+money(cartTotal()),pink);checkout.setOnClickListener(v->checkoutPage());content.addView(checkout,new LinearLayout.LayoutParams(-1,60));}
    }
    TextView qtyButton(String symbol,int c){TextView b=tv(symbol,28);b.setTextColor(Color.rgb(45,45,55));b.setTypeface(null,1);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);b.setPadding(0,0,0,0);b.setBackground(accentBg(Color.WHITE,c));b.setClickable(true);b.setFocusable(true);return b;}
    void showItems(String cat,TextView total,LinearLayout itemArea,LinearLayout cartArea){
        itemArea.removeAllViews();ArrayList<Item> list=db.items(true,cat);itemArea.addView(sectionTitle(cat.toUpperCase(Locale.US)));
        if(list.isEmpty()){TextView empty=tv("No active items in this category. Add them in MENU & ITEMS.",15);empty.setGravity(Gravity.CENTER);itemArea.addView(empty);return;}
        for(Item i:list){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(8,6,8,6);r.setBackground(premiumBg(Color.WHITE));
            TextView name=tv((i.imageUri.length()>0?"🖼️ ":"")+i.name+"\n₹"+money(i.price),15);name.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);r.addView(name,new LinearLayout.LayoutParams(0,70,1));
            TextView minus=qtyButton("−",pista);minus.setContentDescription("Reduce quantity");minus.setOnClickListener(v->{changeQty(i,-1);refreshCart(total,cartArea);showItems(cat,total,itemArea,cartArea);});r.addView(minus,new LinearLayout.LayoutParams(60,60));
            TextView q=tv(""+qtyFor(i),19);q.setGravity(Gravity.CENTER);q.setTypeface(null,1);q.setIncludeFontPadding(false);r.addView(q,new LinearLayout.LayoutParams(52,60));
            TextView plus=qtyButton("+",pink);plus.setContentDescription("Add quantity");plus.setOnClickListener(v->{changeQty(i,1);refreshCart(total,cartArea);showItems(cat,total,itemArea,cartArea);});r.addView(plus,new LinearLayout.LayoutParams(60,60));
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,76);rp.setMargins(0,3,0,3);itemArea.addView(r,rp);
        }
    }
    int qtyFor(Item i){for(CartLine l:cart)if(l.i.id==i.id)return l.qty;return 0;}
    void changeQty(Item i,int delta){for(CartLine l:cart)if(l.i.id==i.id){l.qty+=delta;if(l.qty<=0)cart.remove(l);return;}if(delta>0)cart.add(new CartLine(i,1));}
    void addToCart(Item i){for(CartLine l:cart)if(l.i.id==i.id){l.qty++;return;}cart.add(new CartLine(i,1));}
    void refreshCart(TextView total,LinearLayout area){
        total.setText("Cart: ₹"+money(cartTotal())+" • "+cartQty()+" item(s)");area.removeAllViews();area.addView(sectionTitle("CURRENT CART"));
        for(CartLine l:cart){
            LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(6,8,6,8);r.setBackground(premiumBg(Color.WHITE));
            LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);info.setGravity(Gravity.CENTER_VERTICAL);
            TextView t=tv(l.i.name,15);t.setTypeface(null,1);t.setMaxLines(3);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextView a=tv("₹"+money(l.i.price*l.qty)+"  •  Qty "+l.qty,14);a.setTextColor(Color.rgb(95,95,100));info.addView(t,new LinearLayout.LayoutParams(-1,-2));info.addView(a,new LinearLayout.LayoutParams(-1,-2));r.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            TextView minus=qtyButton("−",pista);minus.setTextSize(28);minus.setMinWidth(60);minus.setMinHeight(60);minus.setOnClickListener(v->{l.qty--;if(l.qty<=0)cart.remove(l);refreshCart(total,area);});r.addView(minus,new LinearLayout.LayoutParams(62,62));
            TextView q=tv(""+l.qty,19);q.setGravity(Gravity.CENTER);q.setTypeface(null,1);r.addView(q,new LinearLayout.LayoutParams(44,62));
            TextView plus=qtyButton("+",pink);plus.setTextSize(28);plus.setMinWidth(60);plus.setMinHeight(60);plus.setOnClickListener(v->{l.qty++;refreshCart(total,area);});r.addView(plus,new LinearLayout.LayoutParams(62,62));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,3,0,3);area.addView(r,lp);
        }
    }
    int cartQty(){int n=0;for(CartLine l:cart)n+=l.qty;return n;}
    double cartTotal(){double x=0;for(CartLine l:cart)x+=l.i.price*l.qty;return x;}
    void checkoutPage(){
        if(cart.isEmpty()){toast("Cart is empty. Add an item first.");showBillCategoryPage();return;}
        base("CHECKOUT");
        content.addView(sectionTitle("SELECTED ITEMS • EDIT BEFORE PAYMENT"));
        Button addMore=btn("＋ ADD MORE ITEMS",blue);
        addMore.setOnClickListener(v->showBillCategoryPage());
        content.addView(addMore,new LinearLayout.LayoutParams(-1,52));
        
        LinearLayout selectedBox=new LinearLayout(this);selectedBox.setOrientation(LinearLayout.VERTICAL);selectedBox.setPadding(10,6,10,6);selectedBox.setBackground(premiumBg(Color.WHITE));
        content.addView(selectedBox,new LinearLayout.LayoutParams(-1,-2));
        TextView summary=tv("SUB TOTAL: ₹"+money(cartTotal()),22);summary.setTypeface(null,1);summary.setPadding(8,14,8,6);content.addView(summary);
        content.addView(sectionTitle("DISCOUNT (OPTIONAL)"));
        RadioGroup mode=new RadioGroup(this);mode.setOrientation(RadioGroup.HORIZONTAL);mode.setPadding(4,2,4,2);
        RadioButton pctMode=new RadioButton(this);pctMode.setId(View.generateViewId());pctMode.setText("Percentage %");pctMode.setTextSize(15);pctMode.setChecked(true);
        RadioButton amtMode=new RadioButton(this);amtMode.setId(View.generateViewId());amtMode.setText("Amount ₹");amtMode.setTextSize(15);
        mode.addView(pctMode,new RadioGroup.LayoutParams(0,58,1));mode.addView(amtMode,new RadioGroup.LayoutParams(0,58,1));content.addView(mode);
        EditText discount=new EditText(this);discount.setHint("Enter discount value");discount.setTextColor(text);discount.setHintTextColor(Color.rgb(130,130,135));discount.setTextSize(18);discount.setInputType(2|8192);discount.setSingleLine(true);discount.setBackground(premiumBg(Color.WHITE));discount.setPadding(18,0,18,0);content.addView(discount,new LinearLayout.LayoutParams(-1,60));
        TextView discountAmt=tv("Discount: ₹0.00",18);TextView finalTotal=tv("TOTAL: ₹"+money(cartTotal()),24);finalTotal.setTypeface(null,1);content.addView(discountAmt);content.addView(finalTotal);
        content.addView(sectionTitle("PAYMENT METHOD"));TextView note=tv("Payment method: Cash",14);content.addView(note);final String[] selected={"Cash"};LinearLayout pm=new LinearLayout(this);pm.setOrientation(LinearLayout.HORIZONTAL);
        for(String m:new String[]{"Cash","UPI","Card","Other"}){Button b=plainBtn(m);b.setTextSize(14);b.setTypeface(null,1);b.setOnClickListener(v->{selected[0]=m;note.setText("Payment method: "+m);});pm.addView(b,new LinearLayout.LayoutParams(0,54,1));}content.addView(pm);
        Button complete=btn("✓ COMPLETE ORDER",pink);content.addView(complete,new LinearLayout.LayoutParams(-1,60));
        final boolean[] pct={true};
        Runnable recalc=()->{
            double subtotal=cartTotal();String z=discount.getText().toString().trim();double val=0;
            try{if(!z.isEmpty())val=Double.parseDouble(z);}catch(Exception ignored){}
            if(val<0)val=0;if(pct[0]&&val>100)val=100;
            double da=pct[0]?subtotal*val/100.0:Math.min(val,subtotal);double fin=Math.max(0,subtotal-da);
            summary.setText("SUB TOTAL: ₹"+money(subtotal));
            discountAmt.setText(pct[0]?"Discount ("+money(val)+"%): -₹"+money(da):"Discount (₹"+money(da)+"): -₹"+money(da));
            finalTotal.setText("TOTAL: ₹"+money(fin));
            complete.setEnabled(!cart.isEmpty());complete.setAlpha(cart.isEmpty()?0.5f:1f);
        };
        final Runnable[] renderItems=new Runnable[1];
        renderItems[0]=()->{
            selectedBox.removeAllViews();
            if(cart.isEmpty()){
                selectedBox.addView(tv("Your cart is empty. Go back and add items.",15));
                recalc.run();return;
            }
            for(CartLine line:new ArrayList<>(cart)){
                LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(4,7,4,7);
                LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);
                TextView n=tv(line.i.name,15);n.setTypeface(null,1);
                TextView price=tv("₹"+money(line.i.price)+" each",12);price.setTextColor(Color.rgb(105,105,110));
                TextView amount=tv("Line total: ₹"+money(line.i.price*line.qty),13);amount.setTypeface(null,1);
                info.addView(n);info.addView(price);info.addView(amount);
                row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
                TextView minus=qtyButton("−",pista);minus.setTextSize(25);minus.setContentDescription("Decrease quantity for "+line.i.name);minus.setOnClickListener(v->{line.qty--;if(line.qty<=0)cart.remove(line);renderItems[0].run();});
                row.addView(minus,new LinearLayout.LayoutParams(48,50));
                TextView qty=tv(""+line.qty,17);qty.setTypeface(null,1);qty.setGravity(Gravity.CENTER);row.addView(qty,new LinearLayout.LayoutParams(32,50));
                TextView plus=qtyButton("+",pink);plus.setTextSize(25);plus.setContentDescription("Increase quantity for "+line.i.name);plus.setOnClickListener(v->{line.qty++;renderItems[0].run();});
                row.addView(plus,new LinearLayout.LayoutParams(48,50));
                TextView remove=qtyButton("🗑",Color.WHITE);remove.setTextSize(21);remove.setTextColor(Color.rgb(190,45,65));remove.setContentDescription("Delete "+line.i.name);remove.setOnClickListener(v->{cart.remove(line);renderItems[0].run();});
                row.addView(remove,new LinearLayout.LayoutParams(44,50));selectedBox.addView(row);
                View divider=new View(this);divider.setBackgroundColor(Color.rgb(235,235,235));selectedBox.addView(divider,new LinearLayout.LayoutParams(-1,1));
            }
            recalc.run();
        };
        discount.addTextChangedListener(watcher(v->recalc.run()));
        mode.setOnCheckedChangeListener((g,id)->{pct[0]=(id==pctMode.getId());discount.setHint(pct[0]?"Enter discount percentage (0-100)":"Enter discount amount (₹)");recalc.run();});
        discount.setHint("Enter discount percentage (0-100)");
        complete.setOnClickListener(v->{
            if(cart.isEmpty()){toast("Cart is empty. Add an item first.");return;}
            double subtotal=cartTotal();double val=0;String z=discount.getText().toString().trim();
            try{if(!z.isEmpty())val=Double.parseDouble(z);}catch(Exception e){toast("Enter a valid discount");return;}
            if(val<0){toast("Discount cannot be negative");return;}if(pct[0]&&val>100){toast("Percentage discount must be between 0 and 100%");return;}
            double da=pct[0]?subtotal*val/100.0:Math.min(val,subtotal);double fin=Math.max(0,subtotal-da);
            completeBill(selected[0],pct[0]?val:0,da,fin,pct[0]?"PERCENT":"AMOUNT");
        });
        renderItems[0].run();
    }
    void completeBill(String payment,double discountPct,double discountAmount,double finalTotal,String discountType){
        final ArrayList<CartLine> billLines=new ArrayList<>();
        for(CartLine line:cart) billLines.add(new CartLine(line.i,line.qty));
        double subtotal=0;for(CartLine line:billLines)subtotal+=line.i.price*line.qty;
        final double finalSubtotal=subtotal;
        long id=db.saveBill(billLines,finalSubtotal,discountPct,discountAmount,finalTotal,payment,discountType);
        File pdf=makePdf(id,billLines,finalSubtotal,discountPct,discountAmount,finalTotal,payment);
        if(pdf!=null)sendToDrive(pdf,"bill_"+id+".pdf");
        toast("Bill #"+id+" saved");
        String dl=discountType.equals("AMOUNT")?"Discount: ₹"+money(discountAmount):"Discount: "+money(discountPct)+"% (₹"+money(discountAmount)+")";
        new AlertDialog.Builder(this).setTitle("Order completed").setMessage("Bill #"+id+" saved successfully.\nBefore discount: ₹"+money(finalSubtotal)+"\n"+dl+"\nAfter discount: ₹"+money(finalTotal)+"\n\nPrint this bill?")
            .setPositiveButton("PRINT BILL",(dd,ww)->{printThermal(id,billLines,finalSubtotal,discountPct,discountAmount,finalTotal,payment);cart.clear();billing();})
            .setNegativeButton("DONE / SKIP PRINT",(dd,ww)->{cart.clear();billing();}).setCancelable(false).show();
    }


    void menuPage(){
        base("MENU & ITEMS");TextView intro=tv("Organize your menu by category. Tap a category to manage its items.",13);intro.setTextColor(Color.rgb(105,105,110));content.addView(intro);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);Button add=premiumBtn("＋ ADD NEW ITEM",pink);add.setTextSize(15);add.setOnClickListener(v->itemDialog(null,null));top.addView(add,new LinearLayout.LayoutParams(0,56,1));Button cat=premiumBtn("＋ CATEGORY",blue);cat.setOnClickListener(v->categoryDialog(null));top.addView(cat,new LinearLayout.LayoutParams(130,56));content.addView(top,new LinearLayout.LayoutParams(-1,62));
        EditText search=new EditText(this);search.setHint("Search menu items or categories...");search.setSingleLine(true);search.setTextSize(15);search.setPadding(18,0,18,0);search.setBackground(premiumBg(Color.WHITE));content.addView(search,new LinearLayout.LayoutParams(-1,52));LinearLayout listArea=new LinearLayout(this);listArea.setOrientation(LinearLayout.VERTICAL);content.addView(listArea);
        Runnable refresh=()->{listArea.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.US);ArrayList<String> cats=db.categories();if(cats.isEmpty()){listArea.addView(tv("No categories yet. Add a category above.",15));return;}if(q.isEmpty()){for(String c:cats){int count=db.items(false,c).size();LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(10,8,8,8);card.setBackground(premiumBg(Color.WHITE));TextView icon=tv(categoryIcon(c),26);icon.setGravity(Gravity.CENTER);card.addView(icon,new LinearLayout.LayoutParams(44,60));LinearLayout words=new LinearLayout(this);words.setOrientation(LinearLayout.VERTICAL);words.setGravity(Gravity.CENTER_VERTICAL);TextView name=tv(c,17);name.setTypeface(null,1);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);TextView sub=tv(count+" item(s)",12);sub.setTextColor(Color.rgb(115,115,120));words.addView(name,new LinearLayout.LayoutParams(-1,-2));words.addView(sub,new LinearLayout.LayoutParams(-1,-2));words.setOnClickListener(v->categoryPage(c));card.addView(words,new LinearLayout.LayoutParams(0,-2,1));LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.VERTICAL);Button edit=premiumBtn("EDIT",pista);edit.setTextSize(10);edit.setPadding(4,0,4,0);edit.setOnClickListener(v->categoryDialog(c,()->menuPage()));actions.addView(edit,new LinearLayout.LayoutParams(76,38));Button del=premiumBtn("DELETE",Color.rgb(235,105,120));del.setTextSize(10);del.setPadding(4,0,4,0);del.setEnabled(count==0);del.setAlpha(count==0?1f:0.45f);del.setOnClickListener(v->confirmDeleteCategory(c));actions.addView(del,new LinearLayout.LayoutParams(76,38));card.addView(actions);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,5,0,3);listArea.addView(card,lp);}}else{for(String c:cats){ArrayList<Item> matches=new ArrayList<>();for(Item i:db.items(false,c))if(i.name.toLowerCase(Locale.US).contains(q)||c.toLowerCase(Locale.US).contains(q))matches.add(i);if(matches.isEmpty())continue;listArea.addView(sectionTitle(c.toUpperCase(Locale.US)));for(Item i:matches)addMenuRow(i,listArea);}}};
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){refresh.run();}public void afterTextChanged(android.text.Editable e){}});refresh.run();
    }
    void categoryPage(String cat){base(cat.toUpperCase(Locale.US));Button add=premiumBtn("＋ ADD ITEM TO "+cat,pink);add.setOnClickListener(v->itemDialog(null,cat));content.addView(add,new LinearLayout.LayoutParams(-1,56));EditText search=new EditText(this);search.setHint("Search in "+cat+"...");search.setSingleLine(true);search.setBackground(premiumBg(Color.WHITE));content.addView(search,new LinearLayout.LayoutParams(-1,52));LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);content.addView(list);Runnable refresh=()->{list.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.US);for(Item i:db.items(false,cat))if(q.isEmpty()||i.name.toLowerCase(Locale.US).contains(q))addMenuRow(i,list);if(list.getChildCount()==0)list.addView(tv("No items in this category.",15));};search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){refresh.run();}public void afterTextChanged(android.text.Editable e){}});refresh.run();}
    void addMenuRow(Item i,LinearLayout target){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(12,10,10,10);card.setBackground(premiumBg(Color.WHITE));
        TextView pic=tv(i.imageUri.length()>0?"🖼️":"🍨",25);pic.setGravity(Gravity.CENTER);card.addView(pic,new LinearLayout.LayoutParams(48,60));
        LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);info.setGravity(Gravity.CENTER_VERTICAL);TextView name=tv(i.name,16);name.setTypeface(null,1);name.setMaxLines(3);name.setEllipsize(android.text.TextUtils.TruncateAt.END);TextView meta=tv("₹"+money(i.price)+(i.active?"":"  •  HIDDEN"),13);meta.setTextColor(i.active?Color.rgb(100,100,105):Color.rgb(180,120,50));info.addView(name,new LinearLayout.LayoutParams(-1,-2));info.addView(meta,new LinearLayout.LayoutParams(-1,-2));card.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        Button e=premiumBtn("EDIT",pista);e.setTextSize(12);e.setOnClickListener(v->itemDialog(i,i.cat));card.addView(e,new LinearLayout.LayoutParams(66,50));Button h=premiumBtn(i.active?"HIDE":"SHOW",yellow);h.setTextSize(11);h.setOnClickListener(v->{db.setActive(i.id,!i.active);categoryPage(i.cat);});card.addView(h,new LinearLayout.LayoutParams(66,50));Button del=premiumBtn("DELETE",Color.rgb(235,105,120));del.setTextSize(10);del.setTextColor(Color.rgb(190,55,70));del.setOnClickListener(v->confirmDeleteItem(i));card.addView(del,new LinearLayout.LayoutParams(72,50));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,4,0,4);target.addView(card,lp);
    }
    void confirmDeleteItem(Item item){new AlertDialog.Builder(this).setTitle("Delete menu item?").setMessage("Delete \""+item.name+"\" from the menu? Existing saved bills will remain unchanged.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{boolean deleted=db.deleteItem(item.id);if(deleted){toast(item.name+" deleted");}else{toast("Delete failed: item was not found.");}categoryPage(item.cat);}).show();}
    void categoryDialog(final Runnable after){categoryDialog(null,after);}
    void categoryDialog(String oldName,final Runnable after){EditText n=new EditText(this);n.setHint("Category name");n.setSingleLine(true);if(oldName!=null)n.setText(oldName);new AlertDialog.Builder(this).setTitle(oldName==null?"Add New Category":"Edit Category Name").setView(n).setNegativeButton("Cancel",null).setPositiveButton(oldName==null?"ADD":"SAVE",(d,w)->{String c=n.getText().toString().trim();if(c.isEmpty()){toast("Enter a category name");return;}boolean ok=oldName==null?db.addCategory(c):db.renameCategory(oldName,c);if(ok){toast(oldName==null?c+" added":"Category renamed to "+c);if(after!=null)after.run();}else toast("Category already exists or could not be changed");}).show();}
    void confirmDeleteCategory(String category){int count=db.itemCount(category);if(count>0){toast("Delete is allowed only when the category is empty");return;}new AlertDialog.Builder(this).setTitle("Delete category?").setMessage("Delete empty category \""+category+"\"? This cannot be undone.").setNegativeButton("Cancel",null).setPositiveButton("DELETE",(d,w)->{if(db.deleteCategory(category)){toast(category+" deleted");menuPage();}else toast("Category is not empty or could not be deleted");}).show();}
    void itemDialog(Item item,String presetCat){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(20,8,20,8);EditText n=new EditText(this);n.setHint("Item name");EditText p=new EditText(this);p.setHint("Selling price ₹");p.setInputType(2|8192);Spinner c=new Spinner(this);Button addCat=premiumBtn("＋ Add New Category",blue);l.addView(n);l.addView(p);l.addView(c);l.addView(addCat);ArrayList<String> cats=db.categories();if(cats.isEmpty())cats.add("Ice Cream");ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,cats){@Override public View getView(int pos,View v,android.view.ViewGroup parent){TextView t=(TextView)super.getView(pos,v,parent);t.setTextColor(text);t.setTextSize(15);t.setPadding(8,0,8,0);return t;}@Override public View getDropDownView(int pos,View v,android.view.ViewGroup parent){TextView t=(TextView)super.getDropDownView(pos,v,parent);t.setTextColor(text);t.setTextSize(15);t.setPadding(12,12,12,12);return t;}};adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);c.setAdapter(adapter);final String oldName=item==null?"":item.name,oldPrice=item==null?"":money(item.price),oldCat=item==null?"":item.cat;if(item!=null){n.setText(item.name);p.setText(money(item.price));int ix=cats.indexOf(item.cat);if(ix>=0)c.setSelection(ix);}else if(presetCat!=null){int ix=cats.indexOf(presetCat);if(ix>=0)c.setSelection(ix);}addCat.setOnClickListener(v->categoryDialog(()->{ArrayList<String> nc=db.categories();adapter.clear();adapter.addAll(nc);adapter.notifyDataSetChanged();if(!nc.isEmpty())c.setSelection(nc.size()-1);}));AlertDialog d=new AlertDialog.Builder(this).setTitle(item==null?"Add menu item":"Edit menu item").setView(l).setPositiveButton("SAVE",null).setNegativeButton("CANCEL",null).create();d.setOnShowListener(x->{Button save=d.getButton(-1),cancel=d.getButton(-2);save.setTextColor(Color.GRAY);cancel.setTextColor(Color.rgb(90,90,95));View.OnClickListener check=v->{String nn=n.getText().toString().trim(),pp=p.getText().toString().trim(),cc=String.valueOf(c.getSelectedItem());boolean changed=item==null?(nn.length()>0&&cc.length()>0&&validPrice(pp)):( !nn.equals(oldName)||!pp.equals(oldPrice)||!cc.equals(oldCat));save.setEnabled(changed);save.setTextColor(changed?Color.rgb(35,35,45):Color.rgb(170,170,170));};n.addTextChangedListener(watcher(check));p.addTextChangedListener(watcher(check));c.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){check.onClick(null);}public void onNothingSelected(android.widget.AdapterView<?> a){}});check.onClick(null);save.setOnClickListener(v->{try{String name=n.getText().toString().trim();double price=Double.parseDouble(p.getText().toString().trim());String cat=String.valueOf(c.getSelectedItem());if(name.isEmpty()||cat.isEmpty()||price<=0)throw new Exception();if(item==null){db.addItem(name,cat,price,"");toast("Item added");}else{int changed=db.updateItem(item.id,name,cat,price,item.imageUri);if(changed==0){toast("Could not update item");return;}toast("Item updated");}d.dismiss();categoryPage(cat);}catch(Exception e){toast("Enter name, category and valid price");}});});d.show();}
    boolean validPrice(String s){try{return Double.parseDouble(s)>0;}catch(Exception e){return false;}}
    android.text.TextWatcher watcher(final View.OnClickListener x){return new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){x.onClick(null);}public void afterTextChanged(android.text.Editable e){}};}

    void savedBills(){base("SAVED BILLS");ArrayList<BillSummary> bills=db.bills();if(bills.isEmpty()){content.addView(tv("No saved bills yet.",16));return;}for(BillSummary b:bills){String dl=b.discountAmount>0?(b.discountPct>0?"  •  "+money(b.discountPct)+"% off (-₹"+money(b.discountAmount)+")":"  •  -₹"+money(b.discountAmount)+" discount"):"";LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);TextView t=tv("Bill #"+b.id+"  •  "+fmt(new Date(b.ts))+"\n"+b.payment+"  •  ₹"+money(b.total)+dl,15);r.addView(t,new LinearLayout.LayoutParams(0,70,1));Button view=plainBtn("VIEW");view.setTextSize(13);view.setOnClickListener(v->viewBill(b.id));r.addView(view,new LinearLayout.LayoutParams(70,56));content.addView(r,new LinearLayout.LayoutParams(-1,76));}}
    void viewBill(long id){BillData b=db.bill(id);if(b==null)return;base("BILL #"+id);TextView receipt=tv(receiptText(b),14);receipt.setTypeface(Typeface.MONOSPACE);receipt.setTextColor(Color.rgb(35,35,35));receipt.setBackgroundColor(Color.WHITE);receipt.setPadding(14,14,14,14);content.addView(receipt,new LinearLayout.LayoutParams(-1,-2));Button print=btn("🖨️ PRINT THIS BILL",pink);print.setOnClickListener(v->{printThermal(b.id,b.lines,b.subtotal,b.discountPct,b.discountAmount,b.total,b.payment);});content.addView(print,new LinearLayout.LayoutParams(-1,56));Button pdf=btn("📄 SHARE / SAVE PDF",pista);pdf.setOnClickListener(v->{File f=makePdf(b.id,b.lines,b.subtotal,b.discountPct,b.discountAmount,b.total,b.payment);if(f!=null)shareFile(f,"application/pdf");});content.addView(pdf,new LinearLayout.LayoutParams(-1,56));}
    String receiptText(BillData b){StringBuilder s=new StringBuilder();String width="--------------------------------";s.append(centerText(shopName(),32)).append("\n");if(!shopAddress().isEmpty())s.append(centerText(shopAddress(),32)).append("\n");if(!shopContact().isEmpty())s.append(centerText("Phone: "+shopContact(),32)).append("\n");if(!shopGst().isEmpty())s.append(centerText("GSTIN: "+shopGst(),32)).append("\n");s.append("\n").append(centerText("RETAIL INVOICE",32)).append("\n");s.append("Date : ").append(fmt(new Date(b.ts))).append("\n");s.append("Bill No: ").append(b.id).append("\n");s.append("Payment Mode: ").append(b.payment).append("\n");s.append(width).append("\n");s.append(String.format(Locale.US,"%-22s %4s %8s\n","Item","Qty","Amt"));s.append(width).append("\n");for(CartLine q:b.lines){String n=q.i.name;if(n.length()>22)n=n.substring(0,22);s.append(String.format(Locale.US,"%-22s %4d %8s\n",n,q.qty,money(q.i.price*q.qty)));}s.append(width).append("\n");s.append(String.format(Locale.US,"%-20s %12s\n","Sub Total",money(b.subtotal)));if(b.discountAmount>0){String dl=b.discountPct>0?"Discount ("+money(b.discountPct)+"%)":"Discount";s.append(String.format(Locale.US,"%-20s %12s\n",dl,"-"+money(b.discountAmount)));}s.append(String.format(Locale.US,"%-20s %12s\n","TOTAL",money(b.total)));s.append("\n").append(centerText(billFooter(),32)).append("\n");return s.toString();}

    String centerText(String s,int width){if(s.length()>=width)return s;int n=(width-s.length())/2;StringBuilder pad=new StringBuilder();for(int i=0;i<n;i++)pad.append(' ');return pad.toString()+s;}

    void reports(){base("SALES & REPORTS");String[] ranges={"Hourly","Today","Yesterday","This Week","This Month","This Year","All Time","Custom Date"};for(String r:ranges){Button b=btn("📈 "+r,blue);b.setOnClickListener(v->{if(r.equals("Custom Date"))customReport();else reportFor(r);});content.addView(b,new LinearLayout.LayoutParams(-1,58));}}
    void reportFor(String range){Calendar now=Calendar.getInstance();Date end=new Date();Date start;if(range.equals("Hourly"))start=new Date(end.getTime()-3600000);else if(range.equals("Yesterday")){start=dayOffset(-1);end=dayOffset(0);end=new Date(end.getTime()-1);}else if(range.equals("This Week")){now.set(Calendar.DAY_OF_WEEK,now.getFirstDayOfWeek());setMidnight(now);start=now.getTime();}else if(range.equals("This Month")){now.set(Calendar.DAY_OF_MONTH,1);setMidnight(now);start=now.getTime();}else if(range.equals("This Year")){now.set(Calendar.DAY_OF_YEAR,1);setMidnight(now);start=now.getTime();}else if(range.equals("Today")){start=dayOffset(0);}else if(range.equals("All Time")){start=new Date(0);}else start=dayOffset(0);showReport(range,start,end);}
    void setMidnight(Calendar c){c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);}
    Date dayOffset(int d){Calendar c=Calendar.getInstance();setMidnight(c);c.add(Calendar.DAY_OF_YEAR,d);return c.getTime();}
    void customReport(){DatePickerDialog a=new DatePickerDialog(this,(v,y,m,d)->{Calendar c=Calendar.getInstance();c.set(y,m,d);setMidnight(c);Date s=c.getTime();DatePickerDialog b=new DatePickerDialog(this,(v2,y2,m2,d2)->{Calendar e=Calendar.getInstance();e.set(y2,m2,d2,23,59,59);showReport("Custom",s,e.getTime());},y,m,d);b.show();},Calendar.getInstance().get(Calendar.YEAR),Calendar.getInstance().get(Calendar.MONTH),Calendar.getInstance().get(Calendar.DAY_OF_MONTH));a.show();}
    void showReport(String title,Date start,Date end){base(title+" REPORT");Report r=db.report(start.getTime(),end.getTime());content.addView(tv("Period: "+fmt(start)+" → "+fmt(end),13));content.addView(tv("Bills: "+r.bills+"\nSales: ₹"+money(r.sales)+"\nAverage bill: ₹"+money(r.bills==0?0:r.sales/r.bills),22));content.addView(tv("MOST SOLD ITEMS",18));for(ItemStat s:r.items)content.addView(tv("🏆 "+s.name+" — "+s.qty+" sold — ₹"+money(s.revenue),15));Button pdf=btn("📄 Save report PDF + Share + Drive",pink);pdf.setOnClickListener(v->{File f=makeReportPdf(title,r,start,end);if(f!=null){sendToDrive(f,"report_"+slug(title)+"_"+System.currentTimeMillis()+".pdf");shareFile(f,"application/pdf");}});content.addView(pdf);}

    void expenses(){base("EXPENSES");Button add=btn("＋ ADD EXPENSE",yellow);add.setOnClickListener(v->expenseDialog());content.addView(add,new LinearLayout.LayoutParams(-1,58));content.addView(sectionTitle("EXPENSE SUMMARY"));String[] ranges={"Today","Yesterday","This Week","This Month","This Year"};for(String r:ranges){Button b=btn("💸 "+r+" EXPENSES",blue);b.setOnClickListener(v->expenseReport(r));content.addView(b,new LinearLayout.LayoutParams(-1,56));}content.addView(sectionTitle("RECENT EXPENSES"));for(Expense e:db.expenses()){LinearLayout row=new LinearLayout(this);row.setPadding(8,6,8,6);row.setGravity(Gravity.CENTER_VERTICAL);TextView a=tv(fmt(new Date(e.ts))+"\n"+e.note,14);row.addView(a,new LinearLayout.LayoutParams(0,60,1));TextView amt=tv("₹"+money(e.amount),16);amt.setTypeface(null,1);row.addView(amt);content.addView(row);}}
    void expenseReport(String range){Date[] p=period(range);long s=p[0].getTime(),e=p[1].getTime();double total=db.expenseTotal(s,e);base("💸 "+range+" EXPENSES");content.addView(tv("Period: "+fmt(p[0])+" → "+fmt(p[1]),13));TextView sum=tv("TOTAL EXPENSES\n₹"+money(total),26);sum.setTypeface(null,1);content.addView(sum);for(Expense x:db.expensesBetween(s,e))content.addView(tv(fmt(new Date(x.ts))+" • "+x.note+" • ₹"+money(x.amount),15));}
    Date[] period(String range){Calendar c=Calendar.getInstance();Date end=new Date();Date start;if(range.equals("Yesterday")){start=dayOffset(-1);end=new Date(dayOffset(0).getTime()-1);}else if(range.equals("This Week")){c.set(Calendar.DAY_OF_WEEK,c.getFirstDayOfWeek());setMidnight(c);start=c.getTime();}else if(range.equals("This Month")){c.set(Calendar.DAY_OF_MONTH,1);setMidnight(c);start=c.getTime();}else if(range.equals("This Year")){c.set(Calendar.DAY_OF_YEAR,1);setMidnight(c);start=c.getTime();}else start=dayOffset(0);return new Date[]{start,end};}
    void expenseDialog(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);EditText n=new EditText(this);n.setHint("Expense description");EditText a=new EditText(this);a.setHint("Amount ₹");a.setInputType(2|8192);l.addView(n);l.addView(a);new AlertDialog.Builder(this).setTitle("Add expense").setView(l).setPositiveButton("Save",(d,w)->{try{db.addExpense(n.getText().toString(),Double.parseDouble(a.getText().toString()));expenses();}catch(Exception e){toast("Invalid amount");}}).setNegativeButton("Cancel",null).show();}

    TextView metricCard(String title,String value,int accent){
        TextView v=tv(title+"\n"+value,17);v.setTypeface(null,1);v.setGravity(Gravity.CENTER);v.setPadding(10,12,10,12);v.setBackground(accentBg(Color.WHITE,accent));return v;
    }
    void businessPage(){
        base("📈 BUSINESS");
        Date[] today=period("Today"), yesterday=period("Yesterday"), thisWeek=period("This Week"), thisMonth=period("This Month"), thisYear=period("This Year");
        Calendar pw=Calendar.getInstance();pw.setTime(thisWeek[0]);pw.add(Calendar.DAY_OF_YEAR,-7);Date lastWeekStart=pw.getTime();Date lastWeekEnd=new Date(thisWeek[0].getTime()-1);
        Calendar pm=Calendar.getInstance();pm.setTime(thisMonth[0]);pm.add(Calendar.MONTH,-1);Date lastMonthStart=pm.getTime();Calendar pmEnd=Calendar.getInstance();pmEnd.setTime(thisMonth[0]);pmEnd.add(Calendar.MILLISECOND,-1);Date lastMonthEnd=pmEnd.getTime();
        Report tr=db.report(today[0].getTime(),today[1].getTime()),yr=db.report(yesterday[0].getTime(),yesterday[1].getTime()),tw=db.report(thisWeek[0].getTime(),thisWeek[1].getTime()),lw=db.report(lastWeekStart.getTime(),lastWeekEnd.getTime()),tm=db.report(thisMonth[0].getTime(),thisMonth[1].getTime()),lm=db.report(lastMonthStart.getTime(),lastMonthEnd.getTime()),ty=db.report(thisYear[0].getTime(),thisYear[1].getTime());
        double te=db.expenseTotal(today[0].getTime(),today[1].getTime()),ye=db.expenseTotal(yesterday[0].getTime(),yesterday[1].getTime()),twe=db.expenseTotal(thisWeek[0].getTime(),thisWeek[1].getTime()),lwe=db.expenseTotal(lastWeekStart.getTime(),lastWeekEnd.getTime()),tme=db.expenseTotal(thisMonth[0].getTime(),thisMonth[1].getTime()),lme=db.expenseTotal(lastMonthStart.getTime(),lastMonthEnd.getTime()),tye=db.expenseTotal(thisYear[0].getTime(),thisYear[1].getTime());
        double todayProfit=tr.sales-te,weekProfit=tw.sales-twe,monthProfit=tm.sales-tme,yearProfit=ty.sales-tye;
        content.addView(tv("Business dashboard",18));
        LinearLayout kpi=new LinearLayout(this);kpi.setOrientation(LinearLayout.VERTICAL);
        TextView p=metricCard("TODAY'S PROFIT / LOSS","₹"+money(todayProfit),todayProfit>=0?pista:pink);p.setTextSize(22);kpi.addView(p,new LinearLayout.LayoutParams(-1,92));
        LinearLayout r1=new LinearLayout(this);r1.setPadding(0,6,0,0);r1.addView(metricCard("TODAY SALES","₹"+money(tr.sales),blue),new LinearLayout.LayoutParams(0,86,1));r1.addView(metricCard("TODAY EXPENSES","₹"+money(te),yellow),new LinearLayout.LayoutParams(0,86,1));kpi.addView(r1);content.addView(kpi);
        content.addView(sectionTitle("PROFIT / LOSS BY PERIOD"));
        addBusinessRow("Today",tr.sales,te,todayProfit,pink);addBusinessRow("This Week",tw.sales,twe,weekProfit,blue);addBusinessRow("This Month",tm.sales,tme,monthProfit,pista);addBusinessRow("This Year",ty.sales,tye,yearProfit,yellow);
        content.addView(sectionTitle("SALES GROWTH"));
        addGrowthCard("Today vs Yesterday",tr.sales,yr.sales,pink);addGrowthCard("This Week vs Last Week",tw.sales,lw.sales,blue);addGrowthCard("This Month vs Last Month",tm.sales,lm.sales,pista);
        content.addView(sectionTitle("MOST SOLD — THIS WEEK"));
        if(tw.items.isEmpty())content.addView(tv("No sales yet this week.",15));else for(ItemStat x:tw.items) addSoldRow(x.name,x.qty,x.revenue,pista);
        content.addView(sectionTitle("ALL SOLD ITEMS — AGGREGATED"));
        Report all=db.report(0,System.currentTimeMillis());if(all.items.isEmpty())content.addView(tv("No sold items yet.",15));else for(ItemStat x:all.items) addSoldRow(x.name,x.qty,x.revenue,blue);
        content.addView(tv("Note: Profit/Loss shown here is an operating result = sales after discounts − recorded expenses. Product/material cost is not included because purchase-cost tracking is not configured yet.",12));
    }
    void addBusinessRow(String title,double a,double b,double result,int accent){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(10,9,10,9);row.setBackground(accentBg(Color.WHITE,accent));
        TextView h=tv(title,16);h.setTypeface(null,1);row.addView(h);TextView d=tv("Sales: ₹"+money(a)+"   •   Expenses: ₹"+money(b)+"\nProfit / Loss: ₹"+money(result),14);d.setTextColor(Color.rgb(75,75,80));row.addView(d);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,4,0,4);content.addView(row,lp);
    }
    void addSoldRow(String title,int qty,double revenue,int accent){TextView v=tv(title+"\nQuantity sold: "+qty+"   •   Sales: ₹"+money(revenue),15);v.setTypeface(null,1);v.setPadding(12,10,12,10);v.setBackground(accentBg(Color.WHITE,accent));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,3,0,3);content.addView(v,lp);}
    void addGrowthCard(String label,double now,double old,int accent){
        String g;if(old==0)g="No previous sales";else{double x=(now-old)*100.0/old;g=(x>=0?"↑ ":"↓ ")+money(Math.abs(x))+"%";}TextView v=metricCard(label,g,accent);content.addView(v,new LinearLayout.LayoutParams(-1,70));
    }
    String growthLine(String label,double now,double old){if(old==0)return label+": New / no previous sales";double g=(now-old)*100.0/old;return label+": "+(g>=0?"↑ ":"↓ ")+money(Math.abs(g))+"%";}

    void printerPage(){base("BLUETOOTH PRINTER");content.addView(tv("Pair a 58mm/80mm ESC/POS Bluetooth thermal printer in Android Bluetooth settings first.",14));Button settings=btn("Open Bluetooth settings",blue);settings.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));content.addView(settings);Button pair=btn("Choose paired printer",pink);pair.setOnClickListener(v->choosePrinter());content.addView(pair);content.addView(tv(selectedPrinter==null?"No printer selected":"Selected printer address: "+selectedPrinter,15));Button test=btn("🖨️ Print test receipt",pista);test.setOnClickListener(v->{ArrayList<CartLine> x=new ArrayList<>();x.add(new CartLine(new Item(0,"Test Ice Cream","Ice Cream",50,"",true),1));printThermal(9999,x,50,"Cash");});content.addView(test);}
    void choosePrinter(){if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},REQUEST_BT);return;}BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();if(a==null){toast("Bluetooth not available");return;}Set<BluetoothDevice> ps=a.getBondedDevices();ArrayList<String> names=new ArrayList<>();ArrayList<BluetoothDevice> ds=new ArrayList<>();for(BluetoothDevice d:ps){names.add(d.getName()+"\n"+d.getAddress());ds.add(d);}if(names.isEmpty()){toast("Pair the printer in Android Bluetooth settings first");return;}new AlertDialog.Builder(this).setTitle("Paired devices").setItems(names.toArray(new String[0]),(d,w)->{selectedPrinter=ds.get(w).getAddress();getPreferences(0).edit().putString("printer",selectedPrinter).apply();printerPage();}).show();}
    void printThermal(long billId,ArrayList<CartLine> lines,double total,String payment){printThermal(billId,lines,total,0,0,total,payment);}
    void printThermal(long billId,ArrayList<CartLine> lines,double subtotal,double discountPct,double discountAmount,double total,String payment){String addr=selectedPrinter; if(addr==null||addr.isEmpty())return;if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)return;new Thread(()->{try{BluetoothDevice d=BluetoothAdapter.getDefaultAdapter().getRemoteDevice(addr);BluetoothSocket s=d.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"));s.connect();OutputStream o=s.getOutputStream();o.write(new byte[]{27,64});o.write(center(shopName()).getBytes("UTF-8"));if(!shopAddress().isEmpty())o.write((shopAddress()+"\n").getBytes("UTF-8"));if(!shopContact().isEmpty())o.write(("Contact: "+shopContact()+"\n").getBytes("UTF-8"));if(!shopGst().isEmpty())o.write(("GSTIN: "+shopGst()+"\n").getBytes("UTF-8"));o.write(("Bill #"+billId+"\n"+new Date()+"\n------------------------------\n").getBytes("UTF-8"));for(CartLine l:lines)o.write((l.i.name+" x"+l.qty+"  "+money(l.i.price*l.qty)+"\n").getBytes("UTF-8"));StringBuilder z=new StringBuilder("------------------------------\nSUB TOTAL Rs. ").append(money(subtotal)).append("\n");if(discountAmount>0){if(discountPct>0)z.append("DISCOUNT ").append(money(discountPct)).append("%  -Rs. ").append(money(discountAmount)).append("\n");else z.append("DISCOUNT  -Rs. ").append(money(discountAmount)).append("\n");}z.append("TOTAL Rs. ").append(money(total)).append("\nPayment: ").append(payment).append("\n").append(billFooter()).append("\n\n\n");o.write(z.toString().getBytes("UTF-8"));o.write(new byte[]{29,86,66,0});o.close();s.close();}catch(Exception e){runOnUiThread(()->toast("Printer failed. Check pairing and printer status."));}}).start();}
    String center(String s){return "              "+s+"\n";}

    String driveFolderId(){return getPreferences(0).getString("driveFolderId","");}
    String driveFolderName(){return getPreferences(0).getString("driveFolderName","");}
    void drivePage(){base("GOOGLE DRIVE");String status=getPreferences(0).getString("lastSync","");String folder=driveFolderId();content.addView(tv(folder.isEmpty()?"☁️ Google Drive is not connected.":"🟢 Connected folder: "+driveFolderName()+"\nLast sync: "+(status.isEmpty()?"Never":status),14));content.addView(tv("Connect with Google, choose the Drive folder for this shop, then sync. On another device, connect the same Google account and choose the same folder, then download the latest shop data.",14));Button connect=btn(folder.isEmpty()?"☁️ Sign in & choose Google Drive folder":"📁 Change Google Drive folder",pista);connect.setOnClickListener(v->{driveFolderIds.clear();driveFolderNames.clear();afterDriveAuth=()->browseDriveFolders("root","My Drive");authorizeDrive();});content.addView(connect);Button sync=btn("⬆️ SYNC ALL SHOP DATA TO DRIVE",pink);sync.setOnClickListener(v->syncNow());content.addView(sync);Button verify=btn("✓ VERIFY DRIVE BACKUP",yellow);verify.setOnClickListener(v->verifyDriveBackup(false));content.addView(verify);Button restore=btn("⬇️ DOWNLOAD LATEST DATA FROM DRIVE",blue);restore.setOnClickListener(v->verifyDriveBackup(true));content.addView(restore);if(!folder.isEmpty()){Button logout=btn("↪ LOG OUT / DISCONNECT DRIVE",yellow);logout.setOnClickListener(v->logoutDrive());content.addView(logout);}content.addView(tv("Note: Google authorization must be configured for this app in Google Cloud before sign-in can succeed. Sync transfers shop data files; avoid editing bills on two devices at the same time.",12));}
    String driveRedirectUri(){
        String clientId=BuildConfig.DRIVE_OAUTH_CLIENT_ID;
        String suffix=".apps.googleusercontent.com";
        if(clientId==null||clientId.trim().isEmpty()||clientId.startsWith("REPLACE_WITH_")) return "";
        String prefix=clientId.endsWith(suffix)?clientId.substring(0,clientId.length()-suffix.length()):clientId;
        return "com.googleusercontent.apps."+prefix+":/oauth2redirect";
    }
    void authorizeDrive(){
        String clientId=BuildConfig.DRIVE_OAUTH_CLIENT_ID;
        String redirect=driveRedirectUri();
        if(redirect.isEmpty()){toast("Setup required: add your Android OAuth Client ID to gradle.properties first.");return;}
        try{
            AuthorizationServiceConfiguration config=new AuthorizationServiceConfiguration(
                Uri.parse("https://accounts.google.com/o/oauth2/v2/auth"),
                Uri.parse("https://oauth2.googleapis.com/token"));
            byte[] random=new byte[32]; new SecureRandom().nextBytes(random);
            String verifier=Base64.encodeToString(random,Base64.URL_SAFE|Base64.NO_PADDING|Base64.NO_WRAP);
            String challenge=Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes("US-ASCII")),Base64.URL_SAFE|Base64.NO_PADDING|Base64.NO_WRAP);
            Map<String,String> extra=new HashMap<>(); extra.put("access_type","offline");
            AuthorizationRequest request=new AuthorizationRequest.Builder(config,clientId,ResponseTypeValues.CODE,Uri.parse(redirect))
                .setScope("https://www.googleapis.com/auth/drive")
                .setCodeVerifier(verifier,challenge,"S256")
                .setPrompt("consent")
                .setAdditionalParameters(extra).build();
            driveAuthService=new AuthorizationService(this);
            int flags=PendingIntent.FLAG_UPDATE_CURRENT;
            if(Build.VERSION.SDK_INT>=31) flags|=PendingIntent.FLAG_MUTABLE;
            Intent completeIntent=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent complete=PendingIntent.getActivity(this,REQUEST_DRIVE_AUTH,completeIntent,flags);
            Intent cancelIntent=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("drive_auth_cancel",true);
            PendingIntent cancel=PendingIntent.getActivity(this,REQUEST_DRIVE_CANCEL,cancelIntent,flags);
            driveAuthService.performAuthorizationRequest(request,complete,cancel);
        }catch(Exception e){toast("Could not start browser authorization: "+e.getMessage());}
    }
    void handleDriveAuthorizationResult(Intent data){
        if(data==null)return;
        if(data.getBooleanExtra("drive_auth_cancel",false)){toast("Google sign-in was cancelled.");return;}
        AuthorizationResponse response=AuthorizationResponse.fromIntent(data);
        AuthorizationException exception=AuthorizationException.fromIntent(data);
        if(response==null){toast("Google authorization failed: "+(exception==null?"no authorization response":exception.errorDescription));return;}
        if(driveAuthService==null)driveAuthService=new AuthorizationService(this);
        driveAuthService.performTokenRequest(response.createTokenExchangeRequest(),(tokenResponse,tokenException)->{
            if(tokenException!=null||tokenResponse==null){runOnUiThread(()->toast("Google token exchange failed: "+(tokenException==null?"no token response":tokenException.errorDescription)));return;}
            driveAccessToken=tokenResponse.accessToken;
            if(tokenResponse.refreshToken!=null&&!tokenResponse.refreshToken.isEmpty())driveRefreshToken=tokenResponse.refreshToken;
            driveTokenExpiresAt=System.currentTimeMillis()+((tokenResponse.accessTokenExpirationTime==null?3600L*1000L:tokenResponse.accessTokenExpirationTime-System.currentTimeMillis()));
            getPreferences(0).edit().putString("driveAccessToken",driveAccessToken).putString("driveRefreshToken",driveRefreshToken).putLong("driveTokenExpiresAt",driveTokenExpiresAt).apply();
            runOnUiThread(()->{if(afterDriveAuth==null&&driveFolderId().isEmpty())afterDriveAuth=()->browseDriveFolders("root","My Drive");runAfterDriveAuth();});
        });
    }
    void runAfterDriveAuth(){Runnable r=afterDriveAuth;afterDriveAuth=null;if(r!=null)r.run();}
    void ensureFreshDriveToken() throws Exception{
        if(driveAccessToken!=null&&!driveAccessToken.isEmpty()&&driveTokenExpiresAt>System.currentTimeMillis()+60000L)return;
        if(driveRefreshToken==null||driveRefreshToken.isEmpty())throw new IOException("Google Drive authorization expired. Tap Connect Google Drive again.");
        String form="client_id="+URLEncoder.encode(BuildConfig.DRIVE_OAUTH_CLIENT_ID,"UTF-8")+"&grant_type=refresh_token&refresh_token="+URLEncoder.encode(driveRefreshToken,"UTF-8");
        HttpURLConnection c=(HttpURLConnection)new URL("https://oauth2.googleapis.com/token").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(20000);c.setReadTimeout(30000);c.setDoOutput(true);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.getOutputStream().write(form.getBytes("UTF-8"));
        int code=c.getResponseCode();InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null){byte[] b=new byte[4096];int n;while((n=in.read(b))>0)out.write(b,0,n);in.close();}byte[] bytes=out.toByteArray();c.disconnect();if(code<200||code>=300)throw new IOException("Google token refresh failed "+code+": "+new String(bytes,"UTF-8"));
        JSONObject j=new JSONObject(new String(bytes,"UTF-8"));driveAccessToken=j.getString("access_token");driveTokenExpiresAt=System.currentTimeMillis()+j.optLong("expires_in",3600)*1000L;getPreferences(0).edit().putString("driveAccessToken",driveAccessToken).putLong("driveTokenExpiresAt",driveTokenExpiresAt).apply();
    }
    void browseDriveFolders(String parentId,String parentName){new Thread(()->{try{String q="mimeType = 'application/vnd.google-apps.folder' and trashed = false and '"+parentId+"' in parents";String url="https://www.googleapis.com/drive/v3/files?q="+URLEncoder.encode(q,"UTF-8")+"&pageSize=1000&orderBy=name&fields=files(id,name,mimeType,parents)";JSONObject result=new JSONObject(new String(driveRequest("GET",url,null,null),"UTF-8"));JSONArray files=result.optJSONArray("files");ArrayList<String> ids=new ArrayList<>(),names=new ArrayList<>();if(files!=null)for(int i=0;i<files.length();i++){JSONObject f=files.getJSONObject(i);ids.add(f.getString("id"));names.add(f.getString("name"));}runOnUiThread(()->showDriveFolders(parentId,parentName,ids,names));}catch(Exception e){runOnUiThread(()->toast("Could not list Google Drive folders: "+e.getMessage()));}}).start();}
    void showDriveFolders(String parentId,String parentName,ArrayList<String> ids,ArrayList<String> names){String[] labels=new String[names.size()+(parentId.equals("root")?0:1)];final int offset=parentId.equals("root")?0:1;if(offset==1){labels[0]="⬅ .. (parent folder)";}for(int i=0;i<names.size();i++)labels[i+offset]="📁 "+names.get(i);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Choose Drive folder\n"+parentName).setItems(labels,(d,which)->{if(offset==1&&which==0){if(driveFolderIds.size()>1){driveFolderIds.remove(driveFolderIds.size()-1);driveFolderNames.remove(driveFolderNames.size()-1);browseDriveFolders(driveFolderIds.get(driveFolderIds.size()-1),driveFolderNames.get(driveFolderNames.size()-1));}else browseDriveFolders("root","My Drive");}else{int ix=which-offset;driveFolderIds.add(ids.get(ix));driveFolderNames.add(names.get(ix));browseDriveFolders(ids.get(ix),names.get(ix));}}).setPositiveButton("Use this folder",(d,w)->{getPreferences(0).edit().putString("driveFolderId",parentId).putString("driveFolderName",parentName).putBoolean("syncPending",true).apply();toast("Drive folder selected: "+parentName);drivePage();}).setNegativeButton("Cancel",null).create();dialog.show();}
    byte[] driveRequest(String method,String address,byte[] body,String contentType)throws Exception{ensureFreshDriveToken();HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setRequestMethod(method);c.setConnectTimeout(20000);c.setReadTimeout(30000);c.setRequestProperty("Authorization","Bearer "+driveAccessToken);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type",contentType==null?"application/octet-stream":contentType);OutputStream o=c.getOutputStream();o.write(body);o.close();}int code=c.getResponseCode();InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);in.close();}byte[] bytes=out.toByteArray();c.disconnect();if(code<200||code>=300)throw new IOException("Google Drive API error "+code+": "+new String(bytes,"UTF-8"));return bytes;}
    String driveFindFile(String name)throws Exception{String escaped=name.replace("\\","\\\\").replace("'","\\'");String q="name = '"+escaped+"' and '"+driveFolderId()+"' in parents and trashed = false";String url="https://www.googleapis.com/drive/v3/files?q="+URLEncoder.encode(q,"UTF-8")+"&pageSize=10&fields=files(id,name)";JSONArray a=new JSONObject(new String(driveRequest("GET",url,null,null),"UTF-8")).optJSONArray("files");return a!=null&&a.length()>0?a.getJSONObject(0).getString("id"):null;}
    void driveUpload(String name,String mime,byte[] data)throws Exception{String id=driveFindFile(name);if(id!=null){driveRequest("PATCH","https://www.googleapis.com/upload/drive/v3/files/"+id+"?uploadType=media",data,mime);return;}String boundary="ich_"+System.currentTimeMillis();ByteArrayOutputStream body=new ByteArrayOutputStream();body.write(("--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n{\"name\":\""+name.replace("\"","\\\"")+"\",\"mimeType\":\""+mime+"\",\"parents\":[\""+driveFolderId()+"\"]}\r\n--"+boundary+"\r\nContent-Type: "+mime+"\r\n\r\n").getBytes("UTF-8"));body.write(data);body.write(("\r\n--"+boundary+"--").getBytes("UTF-8"));driveRequest("POST","https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name",body.toByteArray(),"multipart/related; boundary="+boundary);}
    byte[] driveDownload(String name)throws Exception{String id=driveFindFile(name);if(id==null)throw new FileNotFoundException("File not found in selected Drive folder: "+name);return driveRequest("GET","https://www.googleapis.com/drive/v3/files/"+id+"?alt=media",null,null);}
    void syncNow(){if(driveFolderId().isEmpty()){toast("Connect Google Drive and choose a folder first");drivePage();return;}if(driveAccessToken==null){afterDriveAuth=()->syncNow();authorizeDrive();return;}new Thread(()->{try{driveUpload(SYNC_FILE,"application/json",exportSyncJson(this).getBytes("UTF-8"));driveUpload("sales_latest.csv","text/csv",db.exportSalesCsv().getBytes("UTF-8"));File q=new File(getFilesDir(),"pending_drive");if(q.exists()){File[] files=q.listFiles();if(files!=null)for(File f:files)if(f.isFile()){driveUpload(f.getName(),"application/pdf",readBytes(f));f.delete();}}getPreferences(0).edit().putString("lastSync",fmt(new Date())).putBoolean("syncPending",false).apply();runOnUiThread(()->{toast("Shop data synced to Google Drive");drivePage();});}catch(Exception e){getPreferences(0).edit().putBoolean("syncPending",true).apply();runOnUiThread(()->toast("Drive sync failed: "+e.getMessage()));}}).start();}
    void restoreDrive(){verifyDriveBackup(true);}
    void verifyDriveBackup(boolean restoreAfter){
        if(driveFolderId().isEmpty()){toast("Choose a Google Drive folder first");drivePage();return;}
        if(driveAccessToken==null||driveAccessToken.isEmpty()){afterDriveAuth=()->verifyDriveBackup(restoreAfter);authorizeDrive();return;}
        new Thread(()->{try{
            String json=new String(driveDownload(SYNC_FILE),"UTF-8");
            JSONObject backup=new JSONObject(json);
            JSONArray items=backup.optJSONArray("items"), bills=backup.optJSONArray("bills"), lines=backup.optJSONArray("lines"), categories=backup.optJSONArray("categories");
            if(items==null||bills==null||lines==null||categories==null||backup.optInt("version",0)<3)throw new IOException("Backup is incomplete or has an unsupported format.");
            String exported=backup.has("exported_at")?fmt(new Date(backup.optLong("exported_at"))):"Date unavailable";
            String report="Drive backup verified\n\nFolder: "+driveFolderName()+"\nBackup date: "+exported+"\nCategories: "+categories.length()+"\nMenu items: "+items.length()+"\nBills: "+bills.length()+"\nBill item lines: "+lines.length();
            runOnUiThread(()->{
                if(!restoreAfter){new AlertDialog.Builder(this).setTitle("Drive backup verification").setMessage(report+"\n\nThe backup file is readable and contains the expected data.").setPositiveButton("OK",null).show();return;}
                new AlertDialog.Builder(this).setTitle("Restore shop data from Drive?").setMessage(report+"\n\nRestoring will REPLACE the local menu, bills, sales and expenses on this device. Continue only if this is the correct shop backup.")
                    .setNegativeButton("CANCEL",null).setPositiveButton("RESTORE DATA",(d,w)->{try{importSyncJson(json);toast("Shop data restored and verified from Drive");home();}catch(Exception e){toast("Restore failed: "+e.getMessage());}}).show();
            });
        }catch(Exception e){runOnUiThread(()->toast("Drive backup verification failed: "+e.getMessage()));}}).start();
    }
    void logoutDrive(){String token=driveRefreshToken!=null?driveRefreshToken:driveAccessToken;driveAccessToken=null;driveRefreshToken=null;driveTokenExpiresAt=0L;getPreferences(0).edit().remove("driveAccessToken").remove("driveRefreshToken").remove("driveTokenExpiresAt").remove("driveFolderId").remove("driveFolderName").putBoolean("syncPending",false).apply();if(driveAuthService!=null){driveAuthService.dispose();driveAuthService=null;}if(token!=null)new Thread(()->{try{byte[] b=("token="+URLEncoder.encode(token,"UTF-8")).getBytes("UTF-8");HttpURLConnection c=(HttpURLConnection)new URL("https://oauth2.googleapis.com/revoke").openConnection();c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.getOutputStream().write(b);InputStream in=(c.getResponseCode()<400?c.getInputStream():c.getErrorStream());if(in!=null)in.close();c.disconnect();}catch(Exception ignored){}}).start();toast("Disconnected Google Drive on this device");drivePage();}

    void settingsPage(){base("SHOP SETTINGS");
      content.addView(tv("Edit your shop details at any time. These details apply to new bills and receipts. GSTIN is display-only; tax is not calculated here.",14));
      LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(10,4,10,8);
      EditText name=new EditText(this);name.setHint("Shop name");name.setText(shopName());
      EditText contact=new EditText(this);contact.setHint("Contact number");contact.setInputType(3);contact.setText(shopContact());
      EditText gst=new EditText(this);gst.setHint("GSTIN (optional)");gst.setText(shopGst());
      EditText address=new EditText(this);address.setHint("Shop address (optional)");address.setMinLines(2);address.setGravity(Gravity.TOP);address.setText(shopAddress());
      EditText footer=new EditText(this);footer.setHint("Bill footer message");footer.setText(billFooter());
      l.addView(name);l.addView(contact);l.addView(gst);l.addView(address);l.addView(footer);
      Button save=btn("💾 SAVE SHOP DETAILS",pink);save.setOnClickListener(v->{String n=name.getText().toString().trim();if(n.isEmpty())n="ICE CREAM HOUSE";getPreferences(0).edit().putString("shopName",n).putString("shopContact",contact.getText().toString().trim()).putString("shopGst",gst.getText().toString().trim()).putString("shopAddress",address.getText().toString().trim()).putString("billFooter",footer.getText().toString().trim()).putBoolean("syncPending",true).apply(); scheduleSync(this); toast("Shop details saved");home();});l.addView(save);content.addView(l);
      content.addView(tv("Bill preview\n"+billHeader()+"\n"+billFooter(),15));
      Button clear=btn("⚠️ Clear local data",yellow);clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Clear all local data?").setMessage("This cannot be undone unless you have a Drive backup.").setPositiveButton("Clear",(d,w)->{db.clearAll();toast("Cleared");home();}).setNegativeButton("Cancel",null).show());content.addView(clear);
    }

    File makePdf(long id,ArrayList<CartLine> lines,double subtotal,double discountPct,double discountAmount,double total,String payment){return makeReceiptPdf(id,lines,subtotal,discountPct,discountAmount,total,payment);}
    File makeReceiptPdf(long id,ArrayList<CartLine> lines,double subtotal,double discountPct,double discountAmount,double total,String payment){try{File f=new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),"bill_"+id+".pdf");PdfDocument p=new PdfDocument();PdfDocument.PageInfo pi=new PdfDocument.PageInfo.Builder(360,720,1).create();PdfDocument.Page page=p.startPage(pi);Canvas c=page.getCanvas();Paint pt=new Paint();pt.setColor(Color.BLACK);pt.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.NORMAL));pt.setTextSize(11);float y=24;for(String line:receiptText(new BillData(id,System.currentTimeMillis(),subtotal,discountPct,discountAmount,total,payment,lines,discountPct>0?"PERCENT":"AMOUNT")).split("\n",-1)){c.drawText(line,12,y,pt);y+=15;if(y>690)break;}p.finishPage(page);FileOutputStream o=new FileOutputStream(f);p.writeTo(o);o.close();p.close();return f;}catch(Exception e){toast("PDF failed");return null;}}

    File makeReportPdf(String title,Report r,Date s,Date e){StringBuilder x=new StringBuilder(billHeader()+"\n"+title+" REPORT\n"+fmt(s)+" to "+fmt(e)+"\n\nBills: "+r.bills+"\nSales: ₹"+money(r.sales)+"\nAverage bill: ₹"+money(r.bills==0?0:r.sales/r.bills)+"\n\nMOST SOLD ITEMS\n");for(ItemStat q:r.items)x.append(q.name).append(" — ").append(q.qty).append(" sold — ₹").append(money(q.revenue)).append("\n");return makeSimplePdf(x.toString());}
    String lineText(ArrayList<CartLine> l){StringBuilder s=new StringBuilder();for(CartLine q:l)s.append(q.i.name).append(" x").append(q.qty).append("  ₹").append(money(q.i.price*q.qty)).append("\n");return s.toString();}
    File makeSimplePdf(String textData){try{File f=new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),"icecreamhouse_"+System.currentTimeMillis()+".pdf");PdfDocument p=new PdfDocument();int pageNo=1;PdfDocument.PageInfo pi=new PdfDocument.PageInfo.Builder(576,900,pageNo).create();PdfDocument.Page page=p.startPage(pi);Canvas c=page.getCanvas();Paint pt=new Paint();pt.setTextSize(18);float y=40;for(String line:textData.split("\n")){c.drawText(line,25,y,pt);y+=27;if(y>850){p.finishPage(page);pageNo++;pi=new PdfDocument.PageInfo.Builder(576,900,pageNo).create();page=p.startPage(pi);c=page.getCanvas();y=40;}}p.finishPage(page);FileOutputStream o=new FileOutputStream(f);p.writeTo(o);o.close();p.close();return f;}catch(Exception e){toast("PDF failed");return null;}}
    void shareFile(File f,String mime){Intent i=new Intent(Intent.ACTION_SEND);i.setType(mime);Uri u=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",f);i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(Intent.createChooser(i,"Share file"));}catch(Exception ignored){}}
    static String exportSyncJson(Context c)throws Exception{DB d=new DB(c);JSONObject o=new JSONObject(d.exportAllJson());SharedPreferences p=c.getSharedPreferences(c.getPackageName()+"_preferences",Context.MODE_PRIVATE);JSONObject settings=new JSONObject();settings.put("shopName",p.getString("shopName","ICE CREAM HOUSE"));settings.put("shopContact",p.getString("shopContact",""));settings.put("shopGst",p.getString("shopGst",""));settings.put("shopAddress",p.getString("shopAddress",""));settings.put("billFooter",p.getString("billFooter","Thank you! Visit Again!"));o.put("shop_settings",settings);d.close();return o.toString();}
    static void scheduleSync(Context c){SharedPreferences p=c.getSharedPreferences(c.getPackageName()+"_preferences",Context.MODE_PRIVATE);p.edit().putBoolean("syncPending",true).apply();}
    static void syncWithDrive(Context c)throws Exception{throw new IOException("Open Ice Cream House Manager and tap Sync to Drive to authorize and upload pending data.");}
    static byte[] readFileBytes(File f)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();InputStream in=new FileInputStream(f);byte[] b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);in.close();return o.toByteArray();}
    static void writeTreeFile(Context c,DocumentFile root,String name,String mime,byte[] data)throws Exception{DocumentFile f=root.findFile(name);if(f==null)f=root.createFile(mime,name);if(f==null)throw new IOException("Cannot create Drive file");OutputStream o=c.getContentResolver().openOutputStream(f.getUri(),"wt");if(o==null)throw new IOException("Cannot open Drive file");o.write(data);o.close();}
    void sendToDrive(File f,String name){try{File q=new File(getFilesDir(),"pending_drive");q.mkdirs();File dst=new File(q,name);FileInputStream in=new FileInputStream(f);FileOutputStream out=new FileOutputStream(dst);byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);in.close();out.close();getPreferences(0).edit().putBoolean("syncPending",true).apply();if(driveAccessToken!=null&&!driveFolderId().isEmpty())new Thread(()->{try{driveUpload(name,"application/pdf",readBytes(dst));dst.delete();}catch(Exception ignored){}}).start();}catch(Exception ignored){}}
    byte[] readBytes(File f)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();InputStream in=new FileInputStream(f);byte[] b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);in.close();return o.toByteArray();}

    String fmt(Date d){return new SimpleDateFormat("dd-MMM-yyyy HH:mm",Locale.US).format(d);}String money(double x){return String.format(Locale.US,"%.2f",x);}String slug(String s){return s.replaceAll("[^A-Za-z0-9]+","_");}void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void importSyncJson(String json)throws Exception{JSONObject o=new JSONObject(json);db.importAllJson(json);JSONObject s=o.optJSONObject("shop_settings");if(s!=null){getPreferences(0).edit().putString("shopName",s.optString("shopName","ICE CREAM HOUSE")).putString("shopContact",s.optString("shopContact","")).putString("shopGst",s.optString("shopGst","")).putString("shopAddress",s.optString("shopAddress","")).putString("billFooter",s.optString("billFooter","Thank you! Visit Again!")).putBoolean("syncPending",false).apply();}}

    @Override public void onBackPressed(){if(currentPageTitle.equals(shopName())){super.onBackPressed();return;}if(!pageHistory.isEmpty()){String prev=pageHistory.pop();navigatingBack=true;try{if(prev.equals("NEW BILL"))billing();else if(prev.startsWith("NEW BILL •"))showBillCategoryPage();else if(prev.equals("MENU & ITEMS"))menuPage();else if(prev.equals("SAVED BILLS"))savedBills();else if(prev.equals("SALES & REPORTS"))reports();else if(prev.equals("EXPENSES"))expenses();else if(prev.equals("BUSINESS"))businessPage();else if(prev.equals("BLUETOOTH PRINTER"))printerPage();else if(prev.equals("GOOGLE DRIVE"))drivePage();else if(prev.equals("SHOP SETTINGS"))settingsPage();else home();}finally{navigatingBack=false;}}else{home();}}

    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(intent!=null&&(intent.hasExtra("drive_auth_cancel")||AuthorizationResponse.fromIntent(intent)!=null||AuthorizationException.fromIntent(intent)!=null))handleDriveAuthorizationResult(intent);}
    @Override protected void onActivityResult(int r,int c,Intent data){super.onActivityResult(r,c,data);if(c!=RESULT_OK||data==null)return;if(r==PICK_IMAGE&&pendingImageItem!=null){Uri u=data.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}db.setImage(pendingImageItem.id,u.toString());pendingImageItem=null;menuPage();}else if(r==PICK_SYNC_FILE){try{InputStream in=getContentResolver().openInputStream(data.getData());ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);in.close();importSyncJson(new String(o.toByteArray(),"UTF-8"));toast("Latest data imported to this device");home();}catch(Exception e){toast("Restore failed: "+e.getMessage());}}}

    static class Item{long id;String name,cat,imageUri;double price;boolean active;Item(long i,String n,String c,double p,String u,boolean a){id=i;name=n;cat=c;price=p;imageUri=u;active=a;}}
    static class CartLine{Item i;int qty;CartLine(Item x,int q){i=x;qty=q;}}
    static class BillSummary{long id,ts;double total,subtotal,discountPct,discountAmount;String payment,discountType;BillSummary(long i,long t,double sub,double dp,double da,double x,String p,String dt){id=i;ts=t;subtotal=sub;discountPct=dp;discountAmount=da;total=x;payment=p;discountType=dt;}}
    static class BillData{long id,ts;double total,subtotal,discountPct,discountAmount;String payment,discountType;ArrayList<CartLine> lines;BillData(long i,long t,double sub,double dp,double da,double x,String p,ArrayList<CartLine> l,String dt){id=i;ts=t;subtotal=sub;discountPct=dp;discountAmount=da;total=x;payment=p;lines=l;discountType=dt;}}
    static class Expense{long ts;String note;double amount;Expense(long t,String n,double a){ts=t;note=n;amount=a;}}
    static class ItemStat{String name;int qty;double revenue;ItemStat(String n,int q,double r){name=n;qty=q;revenue=r;}}
    static class Report{int bills;double sales;ArrayList<ItemStat> items=new ArrayList<>();}

    public static class DriveSyncJobService extends android.app.job.JobService{
      @Override public boolean onStartJob(JobParameters params){new Thread(()->{try{if(getSharedPreferences(getPackageName()+"_preferences",MODE_PRIVATE).getBoolean("syncPending",false)) MainActivity.syncWithDrive(this); jobFinished(params,false);}catch(Exception e){jobFinished(params,true);}}).start();return true;}
      @Override public boolean onStopJob(JobParameters params){return true;}
    }

    static class DB extends SQLiteOpenHelper{
      final Context appContext;
      DB(Context c){super(c,"icecreamhouse.db",null,5);appContext=c.getApplicationContext();}
      public void onCreate(android.database.sqlite.SQLiteDatabase d){d.execSQL("CREATE TABLE categories(name TEXT PRIMARY KEY)");d.execSQL("CREATE TABLE items(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT,cat TEXT,price REAL,image TEXT,active INTEGER)");d.execSQL("CREATE TABLE bills(id INTEGER PRIMARY KEY AUTOINCREMENT,ts INTEGER,subtotal REAL,discount_pct REAL,discount_amount REAL,total REAL,payment TEXT,discount_type TEXT)");d.execSQL("CREATE TABLE lines(id INTEGER PRIMARY KEY AUTOINCREMENT,bill INTEGER,item INTEGER,name TEXT,qty INTEGER,price REAL)");d.execSQL("CREATE TABLE expenses(id INTEGER PRIMARY KEY AUTOINCREMENT,ts INTEGER,note TEXT,amount REAL)");seed(d);}
      public void onUpgrade(android.database.sqlite.SQLiteDatabase d,int a,int b){if(a<4){d.execSQL("ALTER TABLE bills ADD COLUMN subtotal REAL NOT NULL DEFAULT 0");d.execSQL("ALTER TABLE bills ADD COLUMN discount_pct REAL NOT NULL DEFAULT 0");d.execSQL("ALTER TABLE bills ADD COLUMN discount_amount REAL NOT NULL DEFAULT 0");d.execSQL("UPDATE bills SET subtotal=total WHERE subtotal=0");}if(a<5){d.execSQL("CREATE TABLE IF NOT EXISTS categories(name TEXT PRIMARY KEY)");android.database.Cursor c=d.rawQuery("SELECT DISTINCT cat FROM items WHERE cat IS NOT NULL AND TRIM(cat)<>''",null);while(c.moveToNext())d.execSQL("INSERT OR IGNORE INTO categories(name) VALUES(?)",new Object[]{c.getString(0)});c.close();d.execSQL("ALTER TABLE bills ADD COLUMN discount_type TEXT NOT NULL DEFAULT 'PERCENT'");}}
      void seed(android.database.sqlite.SQLiteDatabase d){for(String cat:new String[]{"Ice Cream","Toppings","Dessert","Shakes"})d.execSQL("INSERT OR IGNORE INTO categories(name) VALUES(?)",new Object[]{cat});String[][] x={{"Vanilla Scoop","Ice Cream","50"},{"Chocolate Scoop","Ice Cream","60"},{"Strawberry Scoop","Ice Cream","60"},{"Mango Scoop","Ice Cream","60"},{"Butterscotch Scoop","Ice Cream","70"},{"Pista Scoop","Ice Cream","70"},{"Black Currant Scoop","Ice Cream","70"},{"Cookie & Cream Scoop","Ice Cream","80"},{"Rajbhog Scoop","Ice Cream","80"},{"Tender Coconut Scoop","Ice Cream","80"},{"Brown Chocolate Syrup","Toppings","20"},{"White Chocolate Syrup","Toppings","20"},{"Chocolate Wafer Stick","Toppings","15"},{"Fan Wafer Cookies","Toppings","15"},{"Strawberry","Toppings","15"},{"Mango Syrup","Toppings","15"},{"Nuts","Toppings","20"},{"Nuttie","Toppings","20"},{"Sprinkles","Toppings","10"},{"Gems","Toppings","20"},{"Brownie","Dessert","50"},{"White Forest Cake","Dessert","80"},{"Chocolate Cake Slice","Dessert","80"},{"Red Velvet Cake Slice","Dessert","90"},{"Vanilla Sponge Cake","Dessert","70"},{"Classic Vanilla Shake","Shakes","120"},{"Chocolate Shake","Shakes","120"},{"Strawberry Shake","Shakes","120"},{"Mango Shake","Shakes","120"},{"Butterscotch Shake","Shakes","130"},{"Pista Shake","Shakes","130"},{"Black Forest Shake","Shakes","150"},{"Brownie Shake","Shakes","150"},{"Nuttie Shake","Shakes","150"},{"Nuts Shake","Shakes","150"},{"Premium Brownie Blast Shake","Shakes","170"},{"White Forest Shake","Shakes","160"},{"Chocolate Overload Shake","Shakes","170"},{"Strawberry Dream Shake","Shakes","150"},{"Mango Cream Shake","Shakes","150"},{"Gems Shake","Shakes","150"},{"Ice Cream House Special Shake","Shakes","180"}};for(String[] q:x)d.execSQL("INSERT INTO items(name,cat,price,image,active) VALUES(?,?,?,?,1)",new Object[]{q[0],q[1],Double.parseDouble(q[2]),""});}
      ArrayList<String> categories(){ArrayList<String>a=new ArrayList<>();android.database.Cursor c=getReadableDatabase().rawQuery("SELECT name FROM categories ORDER BY name COLLATE NOCASE",null);while(c.moveToNext())a.add(c.getString(0));c.close();return a;}
      int itemCount(String cat){android.database.Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*) FROM items WHERE cat=?",new String[]{cat});int n=0;if(c.moveToFirst())n=c.getInt(0);c.close();return n;}
      boolean renameCategory(String oldName,String newName){String n=newName==null?"":newName.trim();if(n.isEmpty())return false;if(oldName.equals(n))return true;android.database.sqlite.SQLiteDatabase d=getWritableDatabase();android.database.Cursor c=d.rawQuery("SELECT 1 FROM categories WHERE name=?",new String[]{n});boolean exists=c.moveToFirst();c.close();if(exists)return false;d.beginTransaction();try{android.content.ContentValues v=new android.content.ContentValues();v.put("name",n);int changed=d.update("categories",v,"name=?",new String[]{oldName});if(changed==0)return false;android.content.ContentValues iv=new android.content.ContentValues();iv.put("cat",n);d.update("items",iv,"cat=?",new String[]{oldName});d.setTransactionSuccessful();return true;}catch(Exception e){return false;}finally{d.endTransaction();}}
      boolean deleteCategory(String cat){android.database.sqlite.SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{android.database.Cursor c=d.rawQuery("SELECT COUNT(*) FROM items WHERE cat=?",new String[]{cat});int count=0;if(c.moveToFirst())count=c.getInt(0);c.close();if(count!=0)return false;int changed=d.delete("categories","name=?",new String[]{cat});if(changed>0){d.setTransactionSuccessful();return true;}return false;}finally{d.endTransaction();}}
      boolean addCategory(String name){String n=name==null?"":name.trim();if(n.isEmpty())return false;try{long r=getWritableDatabase().insertOrThrow("categories",null,cv("name",n));return r!=-1;}catch(Exception e){return false;}}
      ArrayList<Item> items(boolean activeOnly,String cat){ArrayList<Item>a=new ArrayList<>();android.database.sqlite.SQLiteDatabase d=getReadableDatabase();android.database.Cursor c=d.rawQuery("SELECT id,name,cat,price,image,active FROM items WHERE "+(activeOnly?"active=1 AND ":"")+(cat.length()>0?"cat=?":"1")+" ORDER BY name",cat.length()>0?new String[]{cat}:null);while(c.moveToNext())a.add(new Item(c.getLong(0),c.getString(1),c.getString(2),c.getDouble(3),c.getString(4),c.getInt(5)==1));c.close();return a;}
      void addItem(String n,String c,double p,String u){addCategory(c);getWritableDatabase().execSQL("INSERT INTO items(name,cat,price,image,active) VALUES(?,?,?,?,1)",new Object[]{n,c,p,u});}
      int updateItem(long id,String n,String c,double p,String u){addCategory(c);int changed=getWritableDatabase().update("items",cv("name",n,"cat",c,"price",p,"image",u),"id=?",new String[]{String.valueOf(id)});return changed;}
      boolean deleteItem(long id){int deleted=getWritableDatabase().delete("items","id=?",new String[]{String.valueOf(id)});return deleted>0;}
      void setActive(long id,boolean a){getWritableDatabase().execSQL("UPDATE items SET active=? WHERE id=?",new Object[]{a?1:0,id});}
      void setImage(long id,String u){getWritableDatabase().execSQL("UPDATE items SET image=? WHERE id=?",new Object[]{u,id});}
      long saveBill(ArrayList<CartLine> l,double subtotal,double discountPct,double discountAmount,double total,String payment,String discountType){android.database.sqlite.SQLiteDatabase d=getWritableDatabase();long id=d.insert("bills",null,cv("ts",System.currentTimeMillis(),"subtotal",subtotal,"discount_pct",discountPct,"discount_amount",discountAmount,"total",total,"payment",payment,"discount_type",discountType));for(CartLine q:l)d.execSQL("INSERT INTO lines(bill,item,name,qty,price) VALUES(?,?,?,?,?)",new Object[]{id,q.i.id,q.i.name,q.qty,q.i.price}); MainActivity.scheduleSync(appContext); return id;}
      ContentValues cv(Object...x){ContentValues c=new ContentValues();for(int i=0;i<x.length;i+=2){String k=(String)x[i],v=String.valueOf(x[i+1]);if(x[i+1] instanceof Double)c.put(k,(Double)x[i+1]);else if(x[i+1] instanceof Long)c.put(k,(Long)x[i+1]);else c.put(k,v);}return c;}
      Report report(long s,long e){Report r=new Report();android.database.sqlite.SQLiteDatabase d=getReadableDatabase();android.database.Cursor c=d.rawQuery("SELECT COUNT(*),COALESCE(SUM(total),0) FROM bills WHERE ts BETWEEN ? AND ?",new String[]{""+s,""+e});if(c.moveToFirst()){r.bills=c.getInt(0);r.sales=c.getDouble(1);}c.close();c=d.rawQuery("SELECT name,SUM(qty),SUM(qty*price) rev FROM lines l JOIN bills b ON b.id=l.bill WHERE b.ts BETWEEN ? AND ? GROUP BY name ORDER BY SUM(qty) DESC,SUM(qty*price) DESC",new String[]{""+s,""+e});while(c.moveToNext())r.items.add(new ItemStat(c.getString(0),c.getInt(1),c.getDouble(2)));c.close();return r;}
      void addExpense(String n,double a){getWritableDatabase().execSQL("INSERT INTO expenses(ts,note,amount) VALUES(?,?,?)",new Object[]{System.currentTimeMillis(),n,a}); MainActivity.scheduleSync(appContext);}
      ArrayList<Expense> expenses(){ArrayList<Expense>a=new ArrayList<>();android.database.Cursor c=getReadableDatabase().rawQuery("SELECT ts,note,amount FROM expenses ORDER BY ts DESC",null);while(c.moveToNext())a.add(new Expense(c.getLong(0),c.getString(1),c.getDouble(2)));c.close();return a;}
      double expenseTotal(long s,long e){android.database.Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM expenses WHERE ts BETWEEN ? AND ?",new String[]{""+s,""+e});double x=0;if(c.moveToFirst())x=c.getDouble(0);c.close();return x;}
      ArrayList<Expense> expensesBetween(long s,long e){ArrayList<Expense>a=new ArrayList<>();android.database.Cursor c=getReadableDatabase().rawQuery("SELECT ts,note,amount FROM expenses WHERE ts BETWEEN ? AND ? ORDER BY ts DESC",new String[]{""+s,""+e});while(c.moveToNext())a.add(new Expense(c.getLong(0),c.getString(1),c.getDouble(2)));c.close();return a;}
      ArrayList<BillSummary> bills(){ArrayList<BillSummary>a=new ArrayList<>();android.database.Cursor c=getReadableDatabase().rawQuery("SELECT id,ts,subtotal,discount_pct,discount_amount,total,payment,discount_type FROM bills ORDER BY id DESC",null);while(c.moveToNext())a.add(new BillSummary(c.getLong(0),c.getLong(1),c.getDouble(2),c.getDouble(3),c.getDouble(4),c.getDouble(5),c.getString(6),c.getString(7)));c.close();return a;}
      BillData bill(long id){android.database.sqlite.SQLiteDatabase d=getReadableDatabase();android.database.Cursor c=d.rawQuery("SELECT ts,subtotal,discount_pct,discount_amount,total,payment,discount_type FROM bills WHERE id=?",new String[]{""+id});if(!c.moveToFirst()){c.close();return null;}long ts=c.getLong(0);double subtotal=c.getDouble(1);double discountPct=c.getDouble(2);double discountAmount=c.getDouble(3);double total=c.getDouble(4);String payment=c.getString(5);String discountType=c.getString(6);c.close();ArrayList<CartLine> lines=new ArrayList<>();c=d.rawQuery("SELECT item,name,qty,price FROM lines WHERE bill=? ORDER BY id",new String[]{""+id});while(c.moveToNext())lines.add(new CartLine(new Item(c.getLong(0),c.getString(1),"",c.getDouble(3),"",true),c.getInt(2)));c.close();return new BillData(id,ts,subtotal,discountPct,discountAmount,total,payment,lines,discountType);}
      String exportAllJson(){try{JSONObject out=new JSONObject();out.put("version",5);out.put("exported_at",System.currentTimeMillis());JSONArray itemsA=new JSONArray();android.database.Cursor c=getReadableDatabase().rawQuery("SELECT id,name,cat,price,image,active FROM items",null);while(c.moveToNext()){JSONObject x=new JSONObject();x.put("id",c.getLong(0));x.put("name",c.getString(1));x.put("cat",c.getString(2));x.put("price",c.getDouble(3));x.put("image",c.getString(4));x.put("active",c.getInt(5));itemsA.put(x);}c.close();out.put("items",itemsA);JSONArray catsA=new JSONArray();android.database.Cursor cc=getReadableDatabase().rawQuery("SELECT name FROM categories ORDER BY name",null);while(cc.moveToNext())catsA.put(cc.getString(0));cc.close();out.put("categories",catsA);JSONArray billsA=new JSONArray();c=getReadableDatabase().rawQuery("SELECT id,ts,subtotal,discount_pct,discount_amount,total,payment,discount_type FROM bills",null);while(c.moveToNext()){JSONObject x=new JSONObject();x.put("id",c.getLong(0));x.put("ts",c.getLong(1));x.put("subtotal",c.getDouble(2));x.put("discount_pct",c.getDouble(3));x.put("discount_amount",c.getDouble(4));x.put("total",c.getDouble(5));x.put("payment",c.getString(6));x.put("discount_type",c.getString(7));billsA.put(x);}c.close();out.put("bills",billsA);JSONArray linesA=new JSONArray();c=getReadableDatabase().rawQuery("SELECT id,bill,item,name,qty,price FROM lines",null);while(c.moveToNext()){JSONObject x=new JSONObject();x.put("id",c.getLong(0));x.put("bill",c.getLong(1));x.put("item",c.getLong(2));x.put("name",c.getString(3));x.put("qty",c.getInt(4));x.put("price",c.getDouble(5));linesA.put(x);}c.close();out.put("lines",linesA);JSONArray exA=new JSONArray();c=getReadableDatabase().rawQuery("SELECT id,ts,note,amount FROM expenses",null);while(c.moveToNext()){JSONObject x=new JSONObject();x.put("id",c.getLong(0));x.put("ts",c.getLong(1));x.put("note",c.getString(2));x.put("amount",c.getDouble(3));exA.put(x);}c.close();out.put("expenses",exA);return out.toString();}catch(Exception e){throw new RuntimeException(e);}}
      String exportSalesCsv(){StringBuilder s=new StringBuilder("bill_id,date,total,payment,item,qty,item_price\n");android.database.Cursor c=getReadableDatabase().rawQuery("SELECT b.id,b.ts,b.total,b.payment,l.name,l.qty,l.price FROM bills b LEFT JOIN lines l ON l.bill=b.id ORDER BY b.ts",null);SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US);while(c.moveToNext()){s.append(c.getLong(0)).append(",").append(f.format(new Date(c.getLong(1)))).append(",").append(c.getDouble(2)).append(",\"").append(c.getString(3)).append("\",\"").append(c.getString(4)).append("\",").append(c.getInt(5)).append(",").append(c.getDouble(6)).append("\n");}c.close();return s.toString();}
      void importAllJson(String json)throws Exception{JSONObject o=new JSONObject(json);if(o.optInt("version",0)<3)throw new Exception("Backup is from an older version");android.database.sqlite.SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{d.delete("lines",null,null);d.delete("bills",null,null);d.delete("expenses",null,null);d.delete("items",null,null);d.delete("categories",null,null);JSONArray ca=o.optJSONArray("categories");if(ca!=null){for(int i=0;i<ca.length();i++)d.execSQL("INSERT OR IGNORE INTO categories(name) VALUES(?)",new Object[]{ca.getString(i)});}JSONArray a=o.getJSONArray("items");for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);d.execSQL("INSERT INTO items(id,name,cat,price,image,active) VALUES(?,?,?,?,?,?)",new Object[]{x.getLong("id"),x.getString("name"),x.getString("cat"),x.getDouble("price"),x.optString("image",""),x.getInt("active")});}a=o.getJSONArray("bills");for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);d.execSQL("INSERT INTO bills(id,ts,subtotal,discount_pct,discount_amount,total,payment,discount_type) VALUES(?,?,?,?,?,?,?,?)",new Object[]{x.getLong("id"),x.getLong("ts"),x.optDouble("subtotal",x.getDouble("total")),x.optDouble("discount_pct",0),x.optDouble("discount_amount",0),x.getDouble("total"),x.getString("payment"),x.optString("discount_type","PERCENT")});}a=o.getJSONArray("lines");for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);d.execSQL("INSERT INTO lines(id,bill,item,name,qty,price) VALUES(?,?,?,?,?,?)",new Object[]{x.getLong("id"),x.getLong("bill"),x.getLong("item"),x.getString("name"),x.getInt("qty"),x.getDouble("price")});}a=o.getJSONArray("expenses");for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);d.execSQL("INSERT INTO expenses(id,ts,note,amount) VALUES(?,?,?,?)",new Object[]{x.getLong("id"),x.getLong("ts"),x.getString("note"),x.getDouble("amount")});}d.setTransactionSuccessful();}finally{d.endTransaction();}}
      void clearAll(){android.database.sqlite.SQLiteDatabase d=getWritableDatabase();d.delete("lines",null,null);d.delete("bills",null,null);d.delete("expenses",null,null);d.delete("items",null,null);d.delete("categories",null,null);for(String cat:new String[]{"Ice Cream","Toppings","Dessert","Shakes"})d.execSQL("INSERT OR IGNORE INTO categories(name) VALUES(?)",new Object[]{cat});seed(d);}
    }
}
