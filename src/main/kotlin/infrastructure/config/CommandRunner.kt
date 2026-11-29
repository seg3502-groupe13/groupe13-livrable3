package infrastructure.config

import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

@Component
class CommandRunner(transactionManager: PlatformTransactionManager) {
    private val lock = ReentrantLock()
    private val transactions = TransactionTemplate(transactionManager)

    fun <T> read(work: () -> T): T = lock.withLock(work)

    // Scope the lock around commit so another command cannot read a half-finished change.
    fun <T : Any> write(work: () -> T): T = lock.withLock {
        checkNotNull(transactions.execute { work() })
    }
}
