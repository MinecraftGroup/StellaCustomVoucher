package kr.hqservice.stella.voucher.core.command

import kr.hqservice.framework.command.ArgumentLabel
import kr.hqservice.framework.command.Command
import kr.hqservice.framework.command.CommandExecutor
import kr.hqservice.stella.voucher.core.config.VoucherConfig
import kr.hqservice.stella.voucher.core.service.VoucherService
import net.kyori.adventure.text.minimessage.MiniMessage
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

@Command(label = "스텔라-교환권", isOp = true)
class VoucherCommand(
    private val config: VoucherConfig,
    private val service: VoucherService,
) {
    private val mini = MiniMessage.miniMessage()

    @CommandExecutor(label = "지급", description = "[OP/콘솔] 교환권 아이템을 지급합니다.")
    fun give(
        sender: CommandSender,
        @ArgumentLabel("플레이어") target: Player,
        @ArgumentLabel("교환권키") key: String,
        @ArgumentLabel("수량") amount: Int,
    ) {
        val entry = config.find(key)
        if (entry == null) {
            sender.sendMessage(mini.deserialize("<red>알 수 없는 교환권 키: <white>$key</white> <gray>(/스텔라-교환권 목록)"))
            return
        }
        val given = service.give(target, entry, amount)
        sender.sendMessage(mini.deserialize("<green>${target.name} 에게 ${entry.displayName} <green>x$given 지급 완료."))
    }

    @CommandExecutor(label = "목록", description = "[OP] 등록된 교환권 키 목록.")
    fun list(sender: CommandSender) {
        if (config.vouchers.isEmpty()) {
            sender.sendMessage(mini.deserialize("<yellow>등록된 교환권이 없습니다."))
            return
        }
        sender.sendMessage(mini.deserialize("<gold>── 교환권 목록 (${config.vouchers.size}) ──"))
        config.vouchers.values.forEach { entry ->
            sender.sendMessage(mini.deserialize("<gray>- <white>${entry.key}</white> : ${entry.displayName}"))
        }
    }

    @CommandExecutor(label = "리로드", description = "[OP] 설정을 다시 불러옵니다.")
    fun reload(sender: CommandSender) {
        config.reload()
        sender.sendMessage(mini.deserialize("<green>StellaCustomVoucher 설정을 다시 불러왔습니다."))
    }
}
