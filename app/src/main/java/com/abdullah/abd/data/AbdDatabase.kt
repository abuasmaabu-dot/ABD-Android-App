package com.abdullah.abd.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ShopRecord(
    val posId: String,
    val shopName: String,
    val bindWith: String = "",
    val totalDue: Double = 0.0,
    val collection: Double = 0.0,
    val expense: Double = 0.0,
    val area: String = "",
    val collectionDay: String = ""
)

data class DailySummary(
    val date: String,
    val collections: Double,
    val expenses: Double,
    val commissions: Double,
    val petrolExpenses: Double,
    val wifiExpenses: Double,
    val otherExpenses: Double,
    val parkingExpenses: Double,
    val promotersSalary: Double,
    val promotersCommission: Double,
    val netCollection: Double,
    val pendingBalance: Double
)

class AbdDatabase(context: Context) : SQLiteOpenHelper(context, "abd_collects.db", null, 7) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE shops (
                pos_id TEXT PRIMARY KEY NOT NULL,
                shop_name TEXT NOT NULL,
                bind_with TEXT NOT NULL DEFAULT '',
                total_due REAL NOT NULL DEFAULT 0,
                collection REAL NOT NULL DEFAULT 0,
                expense REAL NOT NULL DEFAULT 0,
                updated_at TEXT NOT NULL,
                area TEXT NOT NULL DEFAULT '',
                collection_day TEXT NOT NULL DEFAULT ''
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE payments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pos_id TEXT NOT NULL,
                amount REAL NOT NULL,
                paid_at TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(pos_id) REFERENCES shops(pos_id)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pos_id TEXT,
                amount REAL NOT NULL,
                spent_at TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'Other'
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE commissions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pos_id TEXT NOT NULL,
                amount REAL NOT NULL,
                recorded_at TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(pos_id) REFERENCES shops(pos_id)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX payments_date_idx ON payments(paid_at)")
        db.execSQL("CREATE INDEX expenses_date_idx ON expenses(spent_at)")
        db.execSQL("CREATE INDEX commissions_date_idx ON commissions(recorded_at)")
        createSubmissionTables(db)
        createWeeklyTables(db)
        createShortageTables(db)
        createExpenseCategories(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE expenses ADD COLUMN category TEXT NOT NULL DEFAULT 'Other'")
        }
        if (oldVersion < 3) createSubmissionTables(db)
        if (oldVersion < 5) createWeeklyTables(db)
        if (oldVersion < 6) createShortageTables(db)
        if (oldVersion < 7) createExpenseCategories(db)
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE shops ADD COLUMN area TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE shops ADD COLUMN collection_day TEXT NOT NULL DEFAULT ''")
        }
    }

    data class OutstandingShortage(val submissionId: Long, val date: String, val original: Double, val settled: Double) {
        val remaining: Double get() = (original - settled).coerceAtLeast(0.0)
    }

    private fun createShortageTables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS shortage_settlements (id INTEGER PRIMARY KEY AUTOINCREMENT, shortage_id INTEGER NOT NULL, payment_submission_id INTEGER NOT NULL, amount REAL NOT NULL, settled_at TEXT NOT NULL, FOREIGN KEY(shortage_id) REFERENCES cash_submissions(id), FOREIGN KEY(payment_submission_id) REFERENCES cash_submissions(id))")
    }

    fun outstandingShortages(): List<OutstandingShortage> {
        val result = mutableListOf<OutstandingShortage>()
        readableDatabase.rawQuery("SELECT s.id, s.submitted_date, s.shortage, COALESCE(SUM(t.amount),0) FROM cash_submissions s LEFT JOIN shortage_settlements t ON t.shortage_id=s.id WHERE s.shortage > 0 GROUP BY s.id HAVING s.shortage-COALESCE(SUM(t.amount),0)>0.005 ORDER BY s.submitted_date,s.id", null).use {
            while (it.moveToNext()) result.add(OutstandingShortage(it.getLong(0),it.getString(1),it.getDouble(2),it.getDouble(3)))
        }
        return result
    }

    fun allocateShortageSettlement(shortageId: Long, paymentSubmissionId: Long, amount: Double) {
        requireOpenWeek()
        require(amount.isFinite() && amount > 0 && shortageId != paymentSubmissionId) { "Invalid settlement" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val shortage = outstandingShortages().firstOrNull { it.submissionId == shortageId } ?: error("No outstanding shortage")
            val available = db.rawQuery("SELECT s.submitted_date, s.submitted_amount-s.total_amount-COALESCE((SELECT SUM(amount) FROM shortage_settlements WHERE payment_submission_id=s.id),0) FROM cash_submissions s WHERE s.id=?", arrayOf(paymentSubmissionId.toString())).use {
                require(it.moveToFirst()) { "Submission not found" }
                require(it.getString(0) >= shortage.date) { "Settlement cannot precede shortage" }
                it.getDouble(1)
            }
            require(amount <= shortage.remaining + 0.000001 && amount <= available + 0.000001) { "Settlement exceeds outstanding balance or actual extra submitted cash" }
            db.insertOrThrow("shortage_settlements",null,ContentValues().apply {
                put("shortage_id",shortageId); put("payment_submission_id",paymentSubmissionId); put("amount",amount); put("settled_at",now())
            })
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    data class SettlementCash(val id: Long, val date: String, val available: Double)
    fun availableSettlementCash(): List<SettlementCash> {
        val result = mutableListOf<SettlementCash>()
        readableDatabase.rawQuery("SELECT s.id,s.submitted_date,s.submitted_amount-s.total_amount-COALESCE((SELECT SUM(amount) FROM shortage_settlements WHERE payment_submission_id=s.id),0) AS available FROM cash_submissions s WHERE s.submitted_amount>s.total_amount ORDER BY s.submitted_date,s.id",null).use {
            while(it.moveToNext()) if(it.getDouble(2)>0.005) result.add(SettlementCash(it.getLong(0),it.getString(1),it.getDouble(2)))
        }
        return result
    }

    private fun createWeeklyTables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS accounting_weeks (week_start TEXT PRIMARY KEY, closed INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE IF NOT EXISTS active_week (id INTEGER PRIMARY KEY CHECK(id = 1), week_start TEXT NOT NULL)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS weekly_shop_archive (
            week_start TEXT NOT NULL, pos_id TEXT NOT NULL, shop_name TEXT NOT NULL,
            bind_with TEXT NOT NULL, total_due REAL NOT NULL, collection REAL NOT NULL,
            expense REAL NOT NULL, area TEXT NOT NULL, collection_day TEXT NOT NULL,
            PRIMARY KEY(week_start, pos_id))""")
    }

    fun isActiveWeekClosed(): Boolean {
        val week = activeWeek() ?: return false
        return readableDatabase.rawQuery("SELECT closed FROM accounting_weeks WHERE week_start = ?", arrayOf(week)).use { it.moveToFirst() && it.getInt(0) == 1 }
    }

    private fun requireOpenWeek() {
        require(!isActiveWeekClosed()) { "Reopen the accounting week before making changes" }
    }

    private fun requireUnsubmittedToday() {
        require(!hasCashSubmission(today())) { "Today's cash submission is already saved. Further cash entries require reconciliation." }
    }



    fun closeActiveWeek(reviewConfirmed: Boolean) {
        require(reviewConfirmed) { "Confirm the weekly review first" }
        val week = activeWeek() ?: error("Import a weekly file first")
        val monday = java.time.LocalDate.parse(week).plusDays(3)
        require(!java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).isBefore(monday)) { "Closing is available after Monday submission" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireOpenWeek()
            val submitted = db.rawQuery("SELECT COUNT(*) FROM cash_submissions WHERE submitted_date = ?", arrayOf(monday.toString())).use { it.moveToFirst() && it.getInt(0) > 0 }
            require(submitted) { "Record Monday cash submission before closing" }
            db.execSQL("INSERT OR REPLACE INTO weekly_shop_archive SELECT ?, pos_id, shop_name, bind_with, total_due, collection, expense, area, collection_day FROM shops", arrayOf(week))
            db.execSQL("UPDATE accounting_weeks SET closed = 1 WHERE week_start = ?", arrayOf(week))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun reopenActiveWeek() {
        val week = activeWeek() ?: error("No active accounting week")
        writableDatabase.execSQL("UPDATE accounting_weeks SET closed = 0 WHERE week_start = ?", arrayOf(week))
    }

    fun activeWeek(): String? = readableDatabase.rawQuery("SELECT week_start FROM active_week WHERE id = 1", null).use {
        if (it.moveToFirst()) it.getString(0) else null
    }

    // Explicit weekly import only. Never add old pending to the authoritative Excel due.
    fun importWeeklyShops(weekStart: String, rows: List<ShopRecord>): Int {
        val date = java.time.LocalDate.parse(weekStart)
        require(date.dayOfWeek == java.time.DayOfWeek.FRIDAY) { "Accounting week must start Friday" }
        require(rows.isNotEmpty() && rows.all { it.posId.isNotBlank() && it.shopName.isNotBlank() && it.totalDue.isFinite() }) { "Invalid import rows" }
        require(rows.map { it.posId.trim() }.distinct().size == rows.size) { "Duplicate POS IDs" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val previous = activeWeek()
            require(previous == null || weekStart >= previous) { "Cannot import an older week into current balances" }
            if (previous == null) {
                require(allShops().none { it.collection != 0.0 || it.expense != 0.0 }) { "Existing transactions require initial week reconciliation" }
            }
            if (previous != null && previous != weekStart) {
                val closed = db.rawQuery("SELECT closed FROM accounting_weeks WHERE week_start = ?", arrayOf(previous)).use { it.moveToFirst() && it.getInt(0) == 1 }
                require(closed) { "Close the previous week before importing a new week" }
                db.execSQL("INSERT OR REPLACE INTO weekly_shop_archive SELECT ?, pos_id, shop_name, bind_with, total_due, collection, expense, area, collection_day FROM shops", arrayOf(previous))
                db.execSQL("UPDATE shops SET total_due = 0, collection = 0, expense = 0")
            }
            db.execSQL("INSERT OR IGNORE INTO accounting_weeks(week_start) VALUES(?)", arrayOf(weekStart))
            val closed = db.rawQuery("SELECT closed FROM accounting_weeks WHERE week_start = ?", arrayOf(weekStart)).use { it.moveToFirst() && it.getInt(0) == 1 }
            require(!closed) { "Week is closed" }
            db.execSQL("INSERT OR REPLACE INTO active_week(id, week_start) VALUES(1, ?)", arrayOf(weekStart))
            rows.forEach { upsertImportedShop(it.copy(bindWith = "ABDULLAH", collection = 0.0, expense = 0.0)) }
            db.setTransactionSuccessful()
            return rows.size
        } finally { db.endTransaction() }
    }

    // Keep statement figures separate from actual cash transactions.
    internal fun saveVerifiedInvoices(rows: List<com.abdullah.abd.InvoicePreview>): Pair<Int, Int> {
        require(rows.isNotEmpty()) { "No invoices selected" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireOpenWeek()
            val week = activeWeek() ?: error("Import the weekly balance Excel first")
            require(rows.all { it.date.toString() == week }) { "Invoice date must match the active accounting week" }
            db.execSQL("""CREATE TABLE IF NOT EXISTS verified_invoices (
                invoice_no TEXT PRIMARY KEY NOT NULL, week_start TEXT NOT NULL,
                pos_id TEXT NOT NULL, shop_name TEXT NOT NULL, customer TEXT NOT NULL,
                period_start TEXT NOT NULL, period_end TEXT NOT NULL,
                sales TEXT NOT NULL, statement_commission TEXT NOT NULL, redeemed TEXT NOT NULL,
                due TEXT NOT NULL, saved_at TEXT NOT NULL, UNIQUE(week_start,pos_id)
            )""")
            var saved = 0
            var duplicates = 0
            rows.forEach { row ->
                val shop = getShop(row.pos) ?: error("Unknown POS: ${row.pos}")
                require(shop.shopName.trim().equals(row.shop.trim(), true)) { "Shop name mismatch: ${row.pos}" }
                require(kotlin.math.abs(shop.totalDue - row.due.toDouble()) < 0.005) { "Excel due mismatch: ${row.pos}. Reconcile before saving." }
                val values = listOf(row.invoice, week, row.pos, row.shop, row.customer, row.from.toString(), row.to.toString(),
                    row.sales.toPlainString(), row.commission.toPlainString(), row.redeem.toPlainString(), row.due.toPlainString())
                val exists = db.rawQuery("SELECT invoice_no,week_start,pos_id,shop_name,customer,period_start,period_end,sales,statement_commission,redeemed,due FROM verified_invoices WHERE invoice_no=? OR (week_start=? AND pos_id=?)", arrayOf(row.invoice,week,row.pos)).use { cursor ->
                    if (!cursor.moveToFirst()) false else {
                        require(values.indices.all { cursor.getString(it) == values[it] } && !cursor.moveToNext()) { "Conflicting saved invoice for POS ${row.pos}" }
                        true
                    }
                }
                if (exists) duplicates++ else {
                    db.insertOrThrow("verified_invoices", null, ContentValues().apply {
                        listOf("invoice_no","week_start","pos_id","shop_name","customer","period_start","period_end","sales","statement_commission","redeemed","due").forEachIndexed { i, key -> put(key,values[i]) }
                        put("saved_at", now())
                    })
                    saved++
                }
            }
            db.setTransactionSuccessful()
            return saved to duplicates
        } finally { db.endTransaction() }
    }

    internal fun verifiedInvoiceCount(): Int {
        val db = readableDatabase
        val week = activeWeek() ?: return 0
        val exists = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='verified_invoices'",null).use { it.moveToFirst() }
        if (!exists) return 0
        return db.rawQuery("SELECT COUNT(*) FROM verified_invoices WHERE week_start=?",arrayOf(week)).use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    private fun createSubmissionTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS cash_submissions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                submitted_date TEXT NOT NULL,
                total_amount REAL NOT NULL,
                submitted_amount REAL NOT NULL,
                shortage REAL NOT NULL,
                receipt_text TEXT NOT NULL DEFAULT '',
                created_at TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS cash_submission_denominations (
                submission_id INTEGER NOT NULL,
                denomination INTEGER NOT NULL,
                note_count INTEGER NOT NULL,
                amount REAL NOT NULL,
                PRIMARY KEY(submission_id, denomination),
                FOREIGN KEY(submission_id) REFERENCES cash_submissions(id)
            )
        """.trimIndent())
    }

    data class SavedCashSubmission(val expected: Double, val submitted: Double, val counts: Map<Int, Int>)

    fun savedCashSubmission(date: String): SavedCashSubmission? {
        val db = readableDatabase
        val row = db.rawQuery("SELECT id,total_amount,submitted_amount FROM cash_submissions WHERE submitted_date=? ORDER BY id DESC LIMIT 1", arrayOf(date)).use {
            if (!it.moveToFirst()) return null
            Triple(it.getLong(0), it.getDouble(1), it.getDouble(2))
        }
        val counts = mutableMapOf<Int, Int>()
        db.rawQuery("SELECT denomination,note_count FROM cash_submission_denominations WHERE submission_id=?", arrayOf(row.first.toString())).use {
            while (it.moveToNext()) counts[it.getInt(0)] = it.getInt(1)
        }
        return SavedCashSubmission(row.second,row.third,counts.toMap())
    }

    fun hasCashSubmission(date: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM cash_submissions WHERE submitted_date = ? LIMIT 1", arrayOf(date)).use { it.moveToFirst() }

    fun saveCashSubmission(
        date: String,
        totalAmount: Double,
        submittedAmount: Double,
        counts: Map<Int, Int>,
        receiptText: String = ""
    ): Long {
        requireOpenWeek()
        require(totalAmount.isFinite() && submittedAmount.isFinite() && totalAmount >= 0 && submittedAmount >= 0) { "Amounts cannot be negative" }
        val allowed = listOf(5, 10, 20, 50, 100, 200, 500, 1000)
        require(counts.all { it.key in allowed && it.value >= 0 }) { "Invalid denomination count" }
        require(kotlin.math.abs(counts.entries.sumOf { it.key * it.value.toDouble() } - submittedAmount) < 0.005) { "Submitted cash must match denomination total" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            require(!db.rawQuery("SELECT 1 FROM cash_submissions WHERE submitted_date = ? LIMIT 1", arrayOf(date)).use { it.moveToFirst() }) { "Cash submission already exists for this date" }
            require(kotlin.math.abs(dailySummary(date).netCollection - totalAmount) < 0.005) { "Daily net changed; review submission" }
            val id = db.insertOrThrow("cash_submissions", null, ContentValues().apply {
                put("submitted_date", date)
                put("total_amount", totalAmount)
                put("submitted_amount", submittedAmount)
                put("shortage", totalAmount - submittedAmount)
                put("receipt_text", receiptText)
                put("created_at", now())
            })
            allowed.forEach { denomination ->
                val count = counts[denomination] ?: 0
                db.insertOrThrow("cash_submission_denominations", null, ContentValues().apply {
                    put("submission_id", id)
                    put("denomination", denomination)
                    put("note_count", count)
                    put("amount", denomination * count.toDouble())
                })
            }
            db.setTransactionSuccessful()
            return id
        } finally {
            db.endTransaction()
        }
    }

    fun upsertImportedShop(shop: ShopRecord) {
        requireOpenWeek()
        require(shop.posId.isNotBlank()) { "POS ID cannot be empty" }
        val db = writableDatabase
        val existing = getShop(shop.posId)
        val values = ContentValues().apply {
            put("pos_id", shop.posId.trim())
            put("shop_name", shop.shopName.trim())
            put("bind_with", shop.bindWith)
            put("total_due", shop.totalDue)
            // Weekly imports update dues only; recorded collections and expenses are preserved.
            put("collection", existing?.collection ?: shop.collection)
            put("expense", existing?.expense ?: shop.expense)
            put("updated_at", now())
            put("area", existing?.area ?: shop.area.trim())
            put("collection_day", existing?.collectionDay ?: shop.collectionDay)
        }
        db.insertWithOnConflict("shops", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun importShops(shops: List<ShopRecord>): Int {
        val db = writableDatabase
        var imported = 0
        db.beginTransaction()
        try {
            shops.filter { it.posId.isNotBlank() && it.shopName.isNotBlank() }.forEach {
                upsertImportedShop(it)
                imported++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return imported
    }

    fun getShop(posId: String): ShopRecord? {
        readableDatabase.query(
            "shops",
            arrayOf("pos_id", "shop_name", "bind_with", "total_due", "collection", "expense", "area", "collection_day"),
            "pos_id = ?",
            arrayOf(posId.trim()),
            null, null, null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return ShopRecord(
                cursor.getString(0), cursor.getString(1), cursor.getString(2),
                cursor.getDouble(3), cursor.getDouble(4), cursor.getDouble(5), cursor.getString(6), cursor.getString(7)
            )
        }
    }

    fun searchShops(query: String = ""): List<ShopRecord> {
        val q = query.trim()
        val sql = if (q.isEmpty()) {
            "SELECT pos_id, shop_name, bind_with, total_due, collection, expense, area, collection_day FROM shops ORDER BY shop_name"
        } else {
            "SELECT pos_id, shop_name, bind_with, total_due, collection, expense, area, collection_day FROM shops WHERE shop_name LIKE ? OR pos_id LIKE ? ORDER BY shop_name"
        }
        readableDatabase.rawQuery(sql, if (q.isEmpty()) null else arrayOf("%$q%", "%$q%")).use { cursor ->
            val result = mutableListOf<ShopRecord>()
            while (cursor.moveToNext()) {
                result += ShopRecord(cursor.getString(0), cursor.getString(1), cursor.getString(2),
                    cursor.getDouble(3), cursor.getDouble(4), cursor.getDouble(5), cursor.getString(6), cursor.getString(7))
            }
            return result
        }
    }

    data class CorrectablePayment(val id: Long, val pos: String, val shop: String, val amount: Double, val time: String, val note: String)

    fun correctablePayments(): List<CorrectablePayment> {
        val date = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).toString()
        val week = activeWeek() ?: return emptyList()
        if (date < week || date > java.time.LocalDate.parse(week).plusDays(6).toString() || isActiveWeekClosed() || hasCashSubmission(date)) return emptyList()
        val db = readableDatabase
        val auditExists = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='payment_corrections'", null).use { it.moveToFirst() }
        val auditFilter = if (auditExists) " AND NOT EXISTS (SELECT 1 FROM payment_corrections c WHERE c.original_id=p.id OR c.reversal_id=p.id)" else ""
        return db.rawQuery("SELECT p.id,p.pos_id,s.shop_name,p.amount,p.paid_at,p.note FROM payments p JOIN shops s ON s.pos_id=p.pos_id WHERE substr(p.paid_at,1,10)=? AND NOT EXISTS (SELECT 1 FROM commissions c WHERE c.pos_id=p.pos_id AND substr(c.recorded_at,1,10)=?)" + auditFilter + " ORDER BY p.id DESC", arrayOf(date,date)).use { cursor ->
            buildList { while(cursor.moveToNext()) add(CorrectablePayment(cursor.getLong(0),cursor.getString(1),cursor.getString(2),cursor.getDouble(3),cursor.getString(4),cursor.getString(5))) }
        }
    }

    fun reverseCollection(paymentId: Long, reason: String) {
        require(reason.trim().length in 3..200) { "Enter a correction reason (3–200 characters)" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val payment = correctablePayments().singleOrNull { it.id == paymentId }
                ?: error("Entry is not eligible for correction. Check date, commission and cash submission.")
            db.execSQL("CREATE TABLE IF NOT EXISTS payment_corrections(original_id INTEGER PRIMARY KEY,reversal_id INTEGER UNIQUE NOT NULL,reason TEXT NOT NULL,corrected_at TEXT NOT NULL)")
            val stamp = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Dubai")).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            val reversalId = db.insertOrThrow("payments",null,ContentValues().apply {
                put("pos_id",payment.pos); put("amount",-payment.amount); put("paid_at",stamp); put("note","REVERSAL #$paymentId: "+reason.trim())
            })
            db.execSQL("UPDATE shops SET collection=collection-? WHERE pos_id=?",arrayOf(payment.amount,payment.pos))
            db.insertOrThrow("payment_corrections",null,ContentValues().apply {
                put("original_id",paymentId); put("reversal_id",reversalId); put("reason",reason.trim()); put("corrected_at",stamp)
            })
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun recordCollection(posId: String, amount: Double, commission: Double = 0.0, note: String = "") {
        requireUnsubmittedToday()
        requireOpenWeek()
        require(amount.isFinite() && amount != 0.0) { "Enter a nonzero collection or credit payout" }
        require(commission.isFinite() && commission >= 0.0 && commission <= amount.coerceAtLeast(0.0)) { "Commission must be between zero and collection" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireUnsubmittedToday()
            requireOpenWeek()
            val shop = getShop(posId) ?: error("Shop not found")
            if (amount < 0) require(shop.totalDue - shop.collection < 0 && amount >= shop.totalDue - shop.collection - 0.000001) { "Payout exceeds remaining shop credit" }
            if (amount > 0) require(shop.totalDue - shop.collection > 0 && amount <= shop.totalDue - shop.collection + 0.000001) { "Collection exceeds remaining balance" }
            db.insertOrThrow("payments", null, ContentValues().apply {
                put("pos_id", posId); put("amount", amount); put("paid_at", now()); put("note", note)
            })
            db.execSQL("UPDATE shops SET collection = collection + ? WHERE pos_id = ?", arrayOf(amount, posId))
            if (commission > 0.0) {
                db.insertOrThrow("commissions", null, ContentValues().apply {
                    put("pos_id", posId); put("amount", commission); put("recorded_at", now()); put("note", note)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun createExpenseCategories(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS expense_categories (name TEXT PRIMARY KEY COLLATE NOCASE, active INTEGER NOT NULL DEFAULT 1)")
        listOf("Wi-Fi", "Petrol", "Parking", "Promoters Salary", "Promoters Commission").forEach {
            db.execSQL("INSERT OR IGNORE INTO expense_categories(name) VALUES (?)", arrayOf(it))
        }
        db.execSQL("INSERT OR IGNORE INTO expense_categories(name) SELECT DISTINCT category FROM expenses WHERE category <> 'Other' AND trim(category) <> ''")
    }

    fun expenseCategories(includeInactive: Boolean = false): List<String> {
        val names = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT name FROM expense_categories " + (if (includeInactive) "" else "WHERE active=1 ") + "ORDER BY rowid", null).use {
            while (it.moveToNext()) names.add(it.getString(0))
        }
        return names
    }

    fun addExpenseCategory(name: String) {
        val clean = name.trim()
        require(clean.isNotEmpty() && clean.length <= 60 && clean.none { it.isISOControl() } && !clean.equals("Other", true)) { "Enter a valid category name (up to 60 characters)" }
        require(expenseCategories(true).none { it.equals(clean, true) }) { "Category already exists" }
        writableDatabase.insertOrThrow("expense_categories", null, ContentValues().apply { put("name", clean) })
    }

    fun setExpenseCategoryActive(name: String, active: Boolean) {
        writableDatabase.update("expense_categories", ContentValues().apply { put("active", if (active) 1 else 0) }, "name = ?", arrayOf(name))
    }

    fun expenseBreakdown(date: String): List<Pair<String, Double>> {
        val result = mutableListOf<Pair<String, Double>>()
        readableDatabase.rawQuery("SELECT category, SUM(amount) FROM expenses WHERE substr(spent_at,1,10)=? GROUP BY category ORDER BY category COLLATE NOCASE", arrayOf(date)).use {
            while (it.moveToNext()) result.add(it.getString(0) to it.getDouble(1))
        }
        return result
    }

    fun recordGeneralExpenses(entries: Map<String, Double>) {
        requireOpenWeek()
        require(entries.isNotEmpty() && entries.all { it.key in expenseCategories() && it.value.isFinite() && it.value > 0 }) { "Invalid expense entries" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            entries.forEach { (category, amount) -> recordExpense(null, amount, "", category) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun recordExpense(posId: String?, amount: Double, note: String = "", category: String = "Other") {
        require(amount.isFinite() && amount > 0.0) { "Expense must be greater than zero" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            requireUnsubmittedToday()
            requireOpenWeek()
            if (!posId.isNullOrBlank()) require(getShop(posId) != null) { "Shop not found" }
            db.insertOrThrow("expenses", null, ContentValues().apply {
                put("pos_id", posId); put("amount", amount); put("spent_at", now()); put("note", note); put("category", category)
            })
            if (!posId.isNullOrBlank()) {
                db.execSQL("UPDATE shops SET expense = expense + ? WHERE pos_id = ?", arrayOf(amount, posId))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun importCollectionEntries(rows: List<Triple<String, Double, Double>>, fingerprint: String) {
        requireOpenWeek()
        require(rows.isNotEmpty() && rows.map { it.first }.distinct().size == rows.size) { "Empty import or duplicate POS IDs" }
        require(fingerprint.matches(Regex("[a-f0-9]{64}"))) { "Invalid import fingerprint" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS collection_imports (fingerprint TEXT PRIMARY KEY, imported_at TEXT NOT NULL)")
            require(!db.rawQuery("SELECT 1 FROM collection_imports WHERE fingerprint = ?", arrayOf(fingerprint)).use { it.moveToFirst() }) { "This collection file was already imported" }
            rows.forEach { (pos, amount, expense) ->
                val shop = getShop(pos) ?: error("Unknown POS $pos")
                val balance = shop.totalDue - shop.collection
                require(amount.isFinite() && expense.isFinite() && expense >= 0) { "Invalid amount for POS $pos" }
                require(amount == 0.0 || (amount > 0 && amount <= balance + 0.000001) || (amount < 0 && balance < 0 && amount >= balance - 0.000001)) { "Collection exceeds remaining balance for POS $pos" }
                if (amount != 0.0) recordCollection(pos, amount, 0.0, "Excel import:$fingerprint")
                if (expense > 0) recordExpense(pos, expense, "Excel import:$fingerprint", "Other")
            }
            db.insertOrThrow("collection_imports", null, ContentValues().apply { put("fingerprint", fingerprint); put("imported_at", now()) })
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun recordMonthlyWifi(posId: String, coveredPos: List<String>, amount: Double) {
        requireOpenWeek()
        val date = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai"))
        require(date.dayOfMonth in 18..24) { "WiFi payment window is the 18th to 24th" }
        require(amount.isFinite() && amount > 0) { "Enter a valid WiFi allowance" }
        val ids = (coveredPos + posId).distinct().sorted()
        val month = java.time.YearMonth.from(date).toString()
        val db = writableDatabase
        db.beginTransaction()
        try {
            ids.forEach { id ->
                require(getShop(id) != null) { "Unknown POS: $id" }
                val paid = db.rawQuery("SELECT note FROM expenses WHERE category = 'Wi-Fi' AND note LIKE ?", arrayOf("WIFI:$month:%")).use { cursor ->
                    var found = false
                    while (cursor.moveToNext()) {
                        if (id in cursor.getString(0).substringAfter("WIFI:$month:").split(",")) found = true
                    }
                    found
                }
                require(!paid) { "WiFi already paid this month for POS $id" }
            }
            recordExpense(posId, amount, "WIFI:$month:" + ids.joinToString(","), "Wi-Fi")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun recordBonusPayment(posId: String, sales: Double, percentage: Double, special: Boolean) {
        requireUnsubmittedToday()
        requireOpenWeek()
        require(sales.isFinite() && sales > 0 && percentage.isFinite() && percentage > 0 && percentage <= 100) { "Invalid sales or percentage" }
        val groups = listOf(
            Triple("Biba", listOf("1231", "2132"), 5.0),
            Triple("Zaman", listOf("3925", "2342"), 5.0),
            Triple("Abdul Samad Star", listOf("1279"), 3.0),
            Triple("Sabkha", listOf("1179", "3751", "1809"), 5.0),
            Triple("Gharib", listOf("1383", "1912"), 3.0)
        )
        val group = groups.firstOrNull { posId in it.second }
        if (!special) require(group != null && percentage == group.third) { "Invalid regular commission group or rate" }
        val week = activeWeek() ?: error("Import an active week first")
        val key = if (special) "SPECIAL:$week:$posId" else "REGULAR:$week:${group!!.first}"
        val db = writableDatabase
        db.beginTransaction()
        try {
            require(getShop(posId) != null) { "Shop not found" }
            val exists = db.rawQuery("SELECT 1 FROM commissions WHERE note = ? LIMIT 1", arrayOf(key)).use { it.moveToFirst() }
            require(!exists) { "Bonus already paid for this week" }
            val amount = kotlin.math.round(sales * percentage) / 100.0
            require(amount.isFinite() && amount > 0) { "Invalid bonus amount" }
            db.insertOrThrow("commissions", null, ContentValues().apply {
                put("pos_id", posId); put("amount", amount); put("recorded_at", now()); put("note", key)
            })
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun reportLedger(kind: String, start: String, end: String): List<List<String>> {
        val query = when (kind) {
            "collection" -> "SELECT substr(paid_at,1,10),pos_id,amount FROM payments WHERE substr(paid_at,1,10) BETWEEN ? AND ? ORDER BY paid_at"
            "expense" -> "SELECT substr(spent_at,1,10),category,COALESCE(pos_id,''),amount FROM expenses WHERE substr(spent_at,1,10) BETWEEN ? AND ? ORDER BY spent_at"
            "wifi" -> "SELECT substr(spent_at,1,10),COALESCE(pos_id,''),amount,note FROM expenses WHERE substr(spent_at,1,10) BETWEEN ? AND ? AND category='Wi-Fi' ORDER BY spent_at"
            "regular" -> "SELECT substr(recorded_at,1,10),pos_id,amount,note FROM commissions WHERE substr(recorded_at,1,10) BETWEEN ? AND ? AND note LIKE 'REGULAR:%' ORDER BY recorded_at"
            "special" -> "SELECT substr(recorded_at,1,10),pos_id,amount,note FROM commissions WHERE substr(recorded_at,1,10) BETWEEN ? AND ? AND note LIKE 'SPECIAL:%' ORDER BY recorded_at"
            "cash" -> "SELECT submitted_date,total_amount,submitted_amount,shortage FROM cash_submissions WHERE submitted_date BETWEEN ? AND ? ORDER BY submitted_date"
            else -> error("Unknown report")
        }
        return readableDatabase.rawQuery(query, arrayOf(start,end)).use { cursor ->
            buildList { while (cursor.moveToNext()) add((0 until cursor.columnCount).map { cursor.getString(it).orEmpty() }) }
        }
    }

    fun dailySummary(date: String = today()): DailySummary {
        val collections = sumForDate("payments", "paid_at", date)
        val expenses = sumForDate("expenses", "spent_at", date)
        val commissions = sumForDate("commissions", "recorded_at", date)
        val petrol = sumExpenseCategory("Petrol", date)
        val wifi = sumExpenseCategory("Wi-Fi", date)
        val other = sumExpenseCategory("Other", date)
        val parking = sumExpenseCategory("Parking", date)
        val promotersSalary = sumExpenseCategory("Promoters Salary", date)
        val promotersCommission = sumExpenseCategory("Promoters Commission", date)
        val pending = readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(MAX(total_due - collection, 0)), 0) FROM shops", null
        ).use { if (it.moveToFirst()) it.getDouble(0) else 0.0 }
        return DailySummary(date, collections, expenses, commissions, petrol, wifi, other, parking, promotersSalary, promotersCommission, collections - commissions - expenses, pending)
    }

    fun updateShopArea(posId: String, area: String, day: String) {
        require(area.isNotBlank() && day in listOf("Friday", "Saturday", "Sunday")) { "Enter an area and collection day" }
        val count = writableDatabase.update("shops", ContentValues().apply { put("area", area.trim()); put("collection_day", day) }, "pos_id = ?", arrayOf(posId))
        require(count == 1) { "Shop not found" }
    }

    // Export a consistent, read-only logical snapshot of application tables.
    internal fun exportDataSnapshot(): org.json.JSONObject {
        val db = readableDatabase
        db.beginTransactionNonExclusive()
        try {
            val tables = org.json.JSONArray()
            val definitions = mutableListOf<Pair<String,String>>()
            db.rawQuery("SELECT name,sql FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name!='android_metadata' ORDER BY name",null).use {
                while (it.moveToNext()) definitions.add(it.getString(0) to it.getString(1))
            }
            definitions.forEach { (name, schema) ->
                require(name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*"))) { "Unexpected table name" }
                val columns = org.json.JSONArray()
                val rows = org.json.JSONArray()
                db.rawQuery("SELECT * FROM \"$name\"",null).use { cursor ->
                    cursor.columnNames.forEach { columns.put(it) }
                    while(cursor.moveToNext()) {
                        val row = org.json.JSONArray()
                        for (index in 0 until cursor.columnCount) {
                            when(cursor.getType(index)) {
                                android.database.Cursor.FIELD_TYPE_NULL -> row.put(org.json.JSONObject.NULL)
                                android.database.Cursor.FIELD_TYPE_INTEGER -> row.put(cursor.getLong(index))
                                android.database.Cursor.FIELD_TYPE_FLOAT -> row.put(cursor.getDouble(index))
                                android.database.Cursor.FIELD_TYPE_BLOB -> row.put(org.json.JSONObject().put("base64",android.util.Base64.encodeToString(cursor.getBlob(index),android.util.Base64.NO_WRAP)))
                                else -> row.put(cursor.getString(index))
                            }
                        }
                        rows.put(row)
                    }
                }
                tables.put(org.json.JSONObject().put("name",name).put("schema",schema).put("columns",columns).put("rows",rows))
            }
            val snapshot = org.json.JSONObject().put("schema_version",db.version).put("tables",tables)
            db.setTransactionSuccessful()
            return snapshot
        } finally { db.endTransaction() }
    }

    // Restore only onto a fresh database. Never execute SQL supplied by a backup.
    internal fun restoreDataSnapshot(snapshot: org.json.JSONObject): Int {
        val db = writableDatabase
        require(snapshot.getInt("format") == 1 && snapshot.getInt("schema_version") == db.version) { "Backup version is incompatible" }
        val core = listOf("shops","accounting_weeks","active_week","weekly_shop_archive","payments","expenses","commissions","cash_submissions","cash_submission_denominations","shortage_settlements","expense_categories")
        val optional = linkedMapOf(
            "field_sales" to salesTable,
            "collection_imports" to "CREATE TABLE IF NOT EXISTS collection_imports (fingerprint TEXT PRIMARY KEY, imported_at TEXT NOT NULL)",
            "verified_invoices" to """CREATE TABLE IF NOT EXISTS verified_invoices (invoice_no TEXT PRIMARY KEY NOT NULL, week_start TEXT NOT NULL, pos_id TEXT NOT NULL, shop_name TEXT NOT NULL, customer TEXT NOT NULL, period_start TEXT NOT NULL, period_end TEXT NOT NULL, sales TEXT NOT NULL, statement_commission TEXT NOT NULL, redeemed TEXT NOT NULL, due TEXT NOT NULL, saved_at TEXT NOT NULL, UNIQUE(week_start,pos_id))""",
            "payment_corrections" to "CREATE TABLE IF NOT EXISTS payment_corrections(original_id INTEGER PRIMARY KEY,reversal_id INTEGER UNIQUE NOT NULL,reason TEXT NOT NULL,corrected_at TEXT NOT NULL)"
        )
        val tables = snapshot.getJSONArray("tables")
        val incoming = linkedMapOf<String,org.json.JSONObject>()
        for (i in 0 until tables.length()) {
            val table = tables.getJSONObject(i)
            val name = table.getString("name")
            require(name in core || name in optional) { "Unknown backup table: $name" }
            require(incoming.put(name,table) == null) { "Duplicate table: $name" }
        }
        require(core.all { it in incoming }) { "Incomplete backup" }
        db.beginTransaction()
        try {
            optional.values.forEach { db.execSQL(it) }
            (core+optional.keys).filter { it != "expense_categories" }.forEach { name ->
                require(db.rawQuery("SELECT COUNT(*) FROM \"$name\"",null).use { it.moveToFirst() && it.getLong(0)==0L }) { "Restore requires an empty database. Existing records were not changed." }
            }
            val defaults = setOf("Wi-Fi","Petrol","Parking","Promoters Salary","Promoters Commission")
            val categories = db.rawQuery("SELECT name,active FROM expense_categories",null).use { cursor ->
                buildList { while(cursor.moveToNext()) add(cursor.getString(0) to cursor.getInt(1)) }
            }
            require(categories.all { it.first in defaults && it.second == 1 }) { "Custom expense categories exist. Restore blocked." }
            db.delete("expense_categories",null,null)
            var count = 0
            (core+optional.keys).forEach { name ->
                val table = incoming[name] ?: return@forEach
                val cols = db.rawQuery("SELECT * FROM \"$name\" LIMIT 0",null).use { it.columnNames.toList() }
                val supplied = table.getJSONArray("columns")
                require(cols == (0 until supplied.length()).map { supplied.getString(it) }) { "Column mismatch: $name" }
                val rows = table.getJSONArray("rows")
                require(rows.length() <= 250000) { "Backup table too large" }
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONArray(i)
                    require(row.length()==cols.size) { "Invalid row in $name" }
                    val values = ContentValues()
                    cols.forEachIndexed { index,col ->
                        when(val v=row.get(index)) {
                            org.json.JSONObject.NULL -> values.putNull(col)
                            is Int -> values.put(col,v)
                            is Long -> values.put(col,v)
                            is Double -> { require(v.isFinite()); values.put(col,v) }
                            is String -> values.put(col,v)
                            else -> error("Unsupported value in $name")
                        }
                    }
                    db.insertOrThrow(name,null,values)
                    count++
                }
            }
            require(db.rawQuery("PRAGMA foreign_key_check",null).use { !it.moveToFirst() }) { "Backup has broken record links" }
            require(db.rawQuery("PRAGMA quick_check",null).use { it.moveToFirst() && it.getString(0)=="ok" }) { "Database verification failed" }
            db.setTransactionSuccessful()
            return count
        } finally { db.endTransaction() }
    }

    private val salesTable = "CREATE TABLE IF NOT EXISTS field_sales (id INTEGER PRIMARY KEY, week_start TEXT NOT NULL, pos_id TEXT NOT NULL, quantity INTEGER NOT NULL, amount REAL NOT NULL, recorded_at TEXT NOT NULL)"

    fun addSale(pos:String,quantity:Int,value:Double,week:String) {
        require(quantity>0 && value.isFinite() && value>0) { "Enter a positive whole ticket count and sales amount" }
        val db=writableDatabase
        db.beginTransaction()
        try {
            requireOpenWeek()
            require(activeWeek()==week) { "Import the current week before recording sales" }
            require(getShop(pos)!=null) { "Shop not found" }
            db.execSQL(salesTable)
            db.insertOrThrow("field_sales",null,ContentValues().apply {
                put("week_start",week);put("pos_id",pos);put("quantity",quantity);put("amount",value);put("recorded_at",now())
            })
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun salesForWeek(week:String):List<List<String>> {
        if(!readableDatabase.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='field_sales'",null).use {it.moveToFirst()}) return emptyList()
        return readableDatabase.rawQuery("SELECT pos_id,quantity,amount FROM field_sales WHERE week_start=? ORDER BY id DESC",arrayOf(week)).use { c ->
            buildList { while(c.moveToNext()) add(listOf(c.getString(0),c.getString(1),c.getString(2))) }
        }
    }

    fun allShops(): List<ShopRecord> = searchShops()

    private fun sumExpenseCategory(category: String, date: String): Double {
        return readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE category = ? AND substr(spent_at, 1, 10) = ?",
            arrayOf(category, date)
        ).use { if (it.moveToFirst()) it.getDouble(0) else 0.0 }
    }

    private fun sumForDate(table: String, column: String, date: String): Double {
        val sql = "SELECT COALESCE(SUM(amount), 0) FROM $table WHERE substr($column, 1, 10) = ?"
        return readableDatabase.rawQuery(sql, arrayOf(date)).use {
            if (it.moveToFirst()) it.getDouble(0) else 0.0
        }
    }

    private fun now(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Dubai") }.format(Date())
    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Dubai") }.format(Date())
}
