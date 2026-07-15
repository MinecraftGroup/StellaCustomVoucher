package kr.hqservice.stella.voucher.core.service

import kr.hqservice.framework.global.core.component.Service
import kr.hqservice.stella.voucher.core.config.VoucherConfig
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.NamespacedKey
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin

/**
 * 교환권 발급/사용. 식별 = PDC(stella_voucher_key). 보상은 콘솔 명령(%player%).
 * 이미 보유(owned-permission) 시 소모하지 않는다. 소모는 명령 실행 후에 처리(권한 미부여 소모 방지).
 */
@Service
class VoucherService(
    private val plugin: Plugin,
    private val config: VoucherConfig,
) {
    private val voucherKey = NamespacedKey(plugin, "stella_voucher_key")
    private val mini = MiniMessage.miniMessage()

    fun voucherKeyOf(item: ItemStack?): String? {
        if (item == null || item.type.isAir) return null
        val meta = item.itemMeta ?: return null
        return meta.persistentDataContainer.get(voucherKey, PersistentDataType.STRING)
    }

    fun createItem(entry: VoucherConfig.VoucherEntry, amount: Int): ItemStack {
        val item = ItemStack(entry.material)
        val meta = item.itemMeta
        meta.displayName(mini.deserialize("<!italic>${entry.displayName}"))
        val lore = entry.lore + listOf("", "<dark_gray>우클릭하여 사용")
        meta.lore(lore.map { mini.deserialize("<!italic>$it") })
        if (entry.customModelData > 0) meta.setCustomModelData(entry.customModelData)
        if (entry.glint) meta.setEnchantmentGlintOverride(true)
        meta.persistentDataContainer.set(voucherKey, PersistentDataType.STRING, entry.key)
        item.itemMeta = meta
        item.amount = amount.coerceIn(1, item.maxStackSize)
        return item
    }

    /** 지급 — 인벤 가득이면 발밑 드롭. 스택 초과 수량은 나눠서 지급. */
    fun give(player: Player, entry: VoucherConfig.VoucherEntry, amount: Int): Int {
        var remaining = amount.coerceAtLeast(1)
        var dropped = 0
        while (remaining > 0) {
            val stack = createItem(entry, remaining.coerceAtMost(64))
            remaining -= stack.amount
            val leftover = player.inventory.addItem(stack)
            leftover.values.forEach { over ->
                player.world.dropItemNaturally(player.location, over)
                dropped += over.amount
            }
        }
        if (dropped > 0) {
            player.sendMessage(mini.deserialize("<yellow>인벤토리가 가득 차 교환권 ${dropped}개를 발밑에 떨어뜨렸습니다."))
        }
        return amount
    }

    /** 우클릭 사용 — 성공 시 true(이벤트 취소용). */
    fun use(player: Player, item: ItemStack): Boolean {
        val key = voucherKeyOf(item) ?: return false
        if (!config.enabled) {
            player.sendMessage(mini.deserialize("<red>지금은 교환권을 사용할 수 없습니다."))
            return true
        }
        val entry = config.find(key)
        if (entry == null) {
            player.sendMessage(mini.deserialize("<red>알 수 없는 교환권입니다. <gray>(key=$key — 운영자에게 문의)"))
            return true
        }
        if (entry.ownedPermission.isNotBlank() && player.hasPermission(entry.ownedPermission)) {
            player.playSound(player.location, Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f)
            player.sendMessage(mini.deserialize(entry.alreadyOwnedMessage))
            return true
        }

        entry.commands.forEach { raw ->
            val command = raw.replace("%player%", player.name)
            runCatching { plugin.server.dispatchCommand(plugin.server.consoleSender, command) }
                .onFailure { plugin.logger.warning("[StellaCustomVoucher] 명령 실패: $command (${it.message})") }
        }
        item.amount = item.amount - 1
        player.playSound(player.location, Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.3f)
        player.sendMessage(mini.deserialize(entry.consumeMessage))
        plugin.logger.info("[StellaCustomVoucher] ${player.name} 교환권 사용: ${entry.key}")
        return true
    }
}
