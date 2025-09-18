package org.blog.damage;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.text.DecimalFormat;

/**
 * 공격자가 피해를 입혔을 때, 공격자에게만
 *   - 채팅(또는 액션바)으로 ❤ (데미지) 출력
 *   - 경험치 오브 "띵" 소리 재생
 * 취소된 타격은 무시. 최종 데미지(getFinalDamage) 기준.
 */
public final class Damage extends JavaPlugin implements Listener {

    /* ===== 설정 ===== */
    // true면 액션바, false면 일반 채팅
    private static final boolean USE_ACTIONBAR = false;

    // true면 플레이어에게 가한 피해만 표시 (몹 타격은 숨김)
    private static final boolean SHOW_ONLY_VS_PLAYERS = true;

    // 너무 작은 값은 무시
    private static final double MIN_DAMAGE_TO_SHOW = 0.01;

    // 소리(경험치 “띵”)
    private static final Sound HIT_SOUND   = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
    private static final float SOUND_VOL   = 1.0f;
    private static final float SOUND_PITCH = 1.2f;

    // 색상: 하트 빨강 / 데미지 하늘빛-청록
    private static final TextColor CYAN_SKY = TextColor.color(0x00E5FF); // 하늘빛
    // 참고로 민트빛 원하면 0x14FFC5, 더 진한 청록 0x00B8D4 등으로 교체 가능

    private final DecimalFormat fmt2 = new DecimalFormat("#.##");

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("HitDing enabled (chat ding with colored heart/number).");
    }

    @Override
    public void onDisable() {
        // no-op
    }

    /**
     * 최종 데미지 기준으로 표시. 취소된 공격은 무시.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        // 대상이 생명체가 아니면 패스
        if (!(e.getEntity() instanceof LivingEntity victim)) return;
        if (SHOW_ONLY_VS_PLAYERS && !(victim instanceof Player)) return;

        Player attacker = resolveAttacker(e.getDamager());
        if (attacker == null) return;
        if (victim.getUniqueId().equals(attacker.getUniqueId())) return; // 자해 무시

        double dmg = e.getFinalDamage(); // 방어/포션 등 반영된 값
        if (dmg < MIN_DAMAGE_TO_SHOW) return;

        // ❤ + 하늘빛 데미지 + (대상 이름 회색)
        String dmgText = fmt2.format(dmg);
        Component msg = Component.empty()
                .append(Component.text("❤ ", NamedTextColor.RED))          // 하트 빨강
                .append(Component.text(dmgText, CYAN_SKY))                  // 데미지 하늘빛-청록
                .append(Component.text(" (" + niceName(victim) + ")", NamedTextColor.GRAY));

        if (USE_ACTIONBAR) attacker.sendActionBar(msg);
        else attacker.sendMessage(msg);

        attacker.playSound(attacker.getLocation(), HIT_SOUND, SOUND_VOL, SOUND_PITCH);
    }

    /** 근접/투사체 모두에서 공격자(Player) 추출 */
    private Player resolveAttacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        if (damager instanceof AbstractArrow arrow && arrow.getShooter() instanceof Player p) return p;
        return null;
    }

    private String niceName(Entity e) {
        if (e instanceof Player p) return p.getName();
        return e.getType().name().toLowerCase().replace('_',' ');
    }
}
