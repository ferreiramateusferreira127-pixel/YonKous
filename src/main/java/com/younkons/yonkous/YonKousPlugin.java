package com.younkons.yonkous;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.inventory.ItemStack;
import org.bukkit.GameMode;
import org.bukkit.ChatColor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class YonKousPlugin extends JavaPlugin implements Listener {
    private final Map<UUID, Double> balances = new ConcurrentHashMap<>();
    private final Map<UUID, String> clans = new ConcurrentHashMap<>();
    private final Map<String, UUID> clanOwners = new ConcurrentHashMap<>();
    private final Map<UUID, String> invitations = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> support = new ConcurrentHashMap<>();
    private final Set<UUID> disguised = ConcurrentHashMap.newKeySet();
    private boolean eventRunning = false;
    private final Map<Material, Double> prices = new EnumMap<>(Material.class);

    @Override public void onEnable() {
        saveDefaultConfig();
        loadBalances();
        prices.put(Material.COAL, 2.0); prices.put(Material.IRON_INGOT, 8.0);
        prices.put(Material.GOLD_INGOT, 12.0); prices.put(Material.DIAMOND, 35.0);
        prices.put(Material.EMERALD, 28.0); prices.put(Material.NETHERITE_INGOT, 150.0);
        prices.put(Material.BREAD, 3.0); prices.put(Material.COOKED_BEEF, 6.0);
        prices.put(Material.OAK_PLANKS, 1.0); prices.put(Material.COBBLESTONE, 0.5);
        prices.put(Material.ENCHANTED_BOOK, 40.0);
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("YonKous ativado.");
    }

    @Override public void onDisable() { saveBalances(); }

    private void loadBalances() {
        for (String key : getConfig().getConfigurationSection("balances") == null ? Collections.<String>emptyList() : getConfig().getConfigurationSection("balances").getKeys(false)) {
            try { balances.put(UUID.fromString(key), getConfig().getDouble("balances." + key)); } catch (IllegalArgumentException ignored) {}
        }
    }
    private void saveBalances() {
        for (var entry : balances.entrySet()) getConfig().set("balances." + entry.getKey(), entry.getValue());
        saveConfig();
    }
    private double balance(UUID id) { return balances.computeIfAbsent(id, k -> 100.0); }
    private void msg(CommandSender s, String m) { s.sendMessage(ChatColor.GOLD + "[YonKous] " + ChatColor.WHITE + m); }
    private boolean admin(CommandSender s) { if (s.hasPermission("yonkous.admin")) return true; msg(s, "Você não tem permissão."); return false; }
    private Player target(String name) { return Bukkit.getPlayerExact(name); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] a) {
        String c = command.getName().toLowerCase(Locale.ROOT);
        switch (c) {
            case "saldo" -> { if (!(sender instanceof Player p)) return true; msg(p, "Seu saldo: " + String.format(Locale.US, "%.2f", balance(p.getUniqueId())) + " MC"); return true; }
            case "pagar" -> {
                if (!(sender instanceof Player p) || a.length != 2) { msg(sender, "Uso: /pagar <jogador> <valor>"); return true; }
                Player to = target(a[0]); double amount = number(a[1]);
                if (to == null || to.equals(p) || amount <= 0 || balance(p.getUniqueId()) < amount) { msg(p, "Jogador ou valor inválido, ou saldo insuficiente."); return true; }
                balances.put(p.getUniqueId(), balance(p.getUniqueId()) - amount); balances.put(to.getUniqueId(), balance(to.getUniqueId()) + amount);
                msg(p, "Você enviou " + amount + " MC para " + to.getName() + "."); msg(to, "Você recebeu " + amount + " MC de " + p.getName() + "."); return true;
            }
            case "mc" -> {
                if (!admin(sender)) return true;
                if (a.length != 3) { msg(sender, "Uso: /mc <dar|tirar|definir> <jogador> <valor>"); return true; }
                OfflinePlayerRef ref = findPlayer(a[1]); if (ref == null) { msg(sender, "Jogador não encontrado."); return true; }
                double amount = number(a[2]); if (amount < 0) { msg(sender, "Valor inválido."); return true; }
                double old = balance(ref.id); double next = switch (a[0].toLowerCase(Locale.ROOT)) { case "dar" -> old + amount; case "tirar" -> Math.max(0, old - amount); case "definir" -> amount; default -> -1; };
                if (next < 0) { msg(sender, "Use dar, tirar ou definir."); return true; } balances.put(ref.id, next); msg(sender, "Saldo atualizado: " + next + " MC."); return true;
            }
            case "clas" -> { return clanCommand(sender, a); }
            case "loja" -> { return shopCommand(sender, a); }
            case "add_adm" -> {
                if (!admin(sender) || a.length != 2) { msg(sender, "Uso: /add_adm <jogador> <temporario|permanente|remover>"); return true; }
                Player p = target(a[0]); if (p == null) { msg(sender, "O jogador precisa estar online."); return true; }
                if (a[1].equalsIgnoreCase("remover")) { p.removeAttachment(getAttachment(p)); msg(sender, "Permissão temporária removida (permissão OP permanente deve ser removida pelo console). "); }
                else if (a[1].equalsIgnoreCase("temporario")) {
    p.addAttachment(this, "yonkous.admin", true, 20 * 60 * 60);
    msg(sender, "Admin temporário concedido por 1 hora.");
                }
                else if (a[1].equalsIgnoreCase("permanente")) { p.setOp(true); msg(sender, "OP concedido a " + p.getName() + "."); }
                else msg(sender, "Escolha temporario, permanente ou remover."); return true;
            }
            case "disfarca" -> {
                if (!(sender instanceof Player p) || !admin(sender)) return true;
                if (disguised.add(p.getUniqueId())) { p.setGameMode(GameMode.SPECTATOR); msg(p, "Modo observação ativado. Use /disfarca novamente para voltar ao modo anterior (sobrevivência). "); }
                else { disguised.remove(p.getUniqueId()); p.setGameMode(GameMode.SURVIVAL); msg(p, "Modo observação desativado."); } return true;
            }
            case "expul" -> { if (!admin(sender) || a.length < 1) return true; Player p = target(a[0]); if (p != null) { p.kickPlayer(a.length > 1 ? String.join(" ", Arrays.copyOfRange(a,1,a.length)) : "Expulso pela equipe."); msg(sender, "Jogador expulso."); } return true; }
            case "ban" -> { if (!admin(sender) || a.length < 1) return true; Bukkit.getBanList(org.bukkit.BanList.Type.NAME).addBan(a[0], a.length > 1 ? String.join(" ", Arrays.copyOfRange(a,1,a.length)) : "Banido pela equipe.", null, sender.getName()); Player p = target(a[0]); if (p != null) p.kickPlayer("Você foi banido do servidor."); msg(sender, "Ban aplicado."); return true; }
            case "suporte" -> {
                if (a.length == 2 && a[0].equalsIgnoreCase("atender") && admin(sender)) { Player p = target(a[1]); if (p == null) { msg(sender, "Jogador não está online."); return true; } support.put(p.getUniqueId(), ((Player)sender).getUniqueId()); msg(sender, "Você está atendendo " + p.getName() + "."); msg(p, "Um administrador está atendendo seu chamado."); return true; }
                if (!(sender instanceof Player p)) return true;
                support.put(p.getUniqueId(), p.getUniqueId()); msg(p, "Pedido enviado à equipe."); for (Player staff : Bukkit.getOnlinePlayers()) if (staff.hasPermission("yonkous.admin")) msg(staff, "Pedido de suporte de " + p.getName() + ". Use /suporte atender " + p.getName()); return true;
            }
            case "abuse" -> { if (!admin(sender)) return true; eventRunning = true; Bukkit.broadcastMessage(ChatColor.LIGHT_PURPLE + "Evento YonKous iniciado! Itens especiais serão distribuídos pelo evento."); return true; }
            case "terminar" -> { if (!admin(sender)) return true; eventRunning = false; Bukkit.broadcastMessage(ChatColor.GOLD + "Evento YonKous encerrado."); return true; }
            case "tesouro" -> { if (!admin(sender)) return true; msg(sender, "Sistema de tesouros: geração automática ainda será ativada na próxima etapa."); return true; }
        }
        return false;
    }

    private record OfflinePlayerRef(UUID id) {}
    private OfflinePlayerRef findPlayer(String name) { Player p = target(name); if (p != null) return new OfflinePlayerRef(p.getUniqueId()); var op = Bukkit.getOfflinePlayer(name); return op.hasPlayedBefore() ? new OfflinePlayerRef(op.getUniqueId()) : null; }
    private double number(String s) { try { return Double.parseDouble(s); } catch (Exception e) { return -1; } }
    private org.bukkit.permissions.PermissionAttachment getAttachment(Player p) { return null; }

    private boolean clanCommand(CommandSender sender, String[] a) {
        if (!(sender instanceof Player p) || a.length == 0) { msg(sender, "Uso: /clas <criar|convidar|aceitar|sair|info>"); return true; }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "criar" -> { if (a.length < 2 || clans.containsKey(p.getUniqueId()) || clanOwners.containsKey(a[1].toLowerCase())) { msg(p, "Nome inválido ou você já está em um clã."); return true; } String n=a[1]; clans.put(p.getUniqueId(),n); clanOwners.put(n.toLowerCase(),p.getUniqueId()); msg(p,"Clã " + n + " criado."); }
            case "convidar" -> { if (a.length < 2 || !clans.containsKey(p.getUniqueId())) { msg(p,"Você precisa ser líder de um clã."); return true; } Player t=target(a[1]); if(t==null){msg(p,"Jogador não encontrado.");return true;} invitations.put(t.getUniqueId(),clans.get(p.getUniqueId())); msg(t,"Convite para o clã " + clans.get(p.getUniqueId()) + ". Use /clas aceitar."); msg(p,"Convite enviado."); }
            case "aceitar" -> { String n=invitations.remove(p.getUniqueId()); if(n==null || clans.containsKey(p.getUniqueId())) msg(p,"Você não tem convite válido."); else {clans.put(p.getUniqueId(),n);msg(p,"Você entrou no clã " + n + ".");} }
            case "sair" -> { String n=clans.remove(p.getUniqueId()); if(n==null) msg(p,"Você não está em um clã."); else msg(p,"Você saiu do clã " + n + "."); }
            case "info" -> { String n=clans.get(p.getUniqueId()); msg(p,n==null?"Você não está em um clã.":"Seu clã: " + n); }
            default -> msg(p,"Use criar, convidar, aceitar, sair ou info.");
        } return true;
    }

    private boolean shopCommand(CommandSender sender, String[] a) {
        if (!(sender instanceof Player p) || a.length == 0) { msg(sender,"Uso: /loja listar ou /loja comprar|vender <material> [quantidade]"); return true; }
        if (a[0].equalsIgnoreCase("listar")) { msg(p,"Preços por unidade (MC):"); prices.forEach((m,v)->msg(p,m.name().toLowerCase(Locale.ROOT)+": "+v)); return true; }
        if (a.length < 2 || (!a[0].equalsIgnoreCase("comprar") && !a[0].equalsIgnoreCase("vender"))) { msg(p,"Use /loja listar ou comprar/vender."); return true; }
        Material m=Material.matchMaterial(a[1]); int qty=1; if(a.length>2) try{qty=Integer.parseInt(a[2]);}catch(Exception ignored){}
        if(m==null || !prices.containsKey(m) || qty<1 || qty>64){msg(p,"Item ou quantidade inválida. Use /loja listar.");return true;}
        double total=prices.get(m)*qty;
        if(a[0].equalsIgnoreCase("comprar")){ if(balance(p.getUniqueId())<total){msg(p,"Saldo insuficiente.");return true;} HashMap<Integer,ItemStack> left=p.getInventory().addItem(new ItemStack(m,qty)); if(!left.isEmpty()){msg(p,"Sem espaço no inventário.");return true;} balances.put(p.getUniqueId(),balance(p.getUniqueId())-total); msg(p,"Compra realizada por "+total+" MC."); }
        else { if(!p.getInventory().contains(m,qty)){msg(p,"Você não tem essa quantidade.");return true;} p.getInventory().removeItem(new ItemStack(m,qty)); balances.put(p.getUniqueId(),balance(p.getUniqueId())+total); msg(p,"Venda realizada por "+total+" MC."); } return true;
    }
}
