package com.sidra.fox.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.migration.Migration
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages", indices = [Index(value = ["conversationId", "timestamp"])])
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val text: String,
    val timestamp: Long,
    val pinned: Boolean = false,
    val feedback: Int = 0,
    @ColumnInfo(defaultValue = "'default'") val conversationId: String = "default",
    val editedAt: Long? = null,
    val replyToMessageId: Long? = null,
    val attachmentUri: String? = null
)

@Entity(tableName = "knowledge_pairs", indices = [Index(value = ["projectId", "questionKey"], unique = true)])
data class KnowledgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val question: String,
    val answer: String,
    val source: String = "manual",
    @ColumnInfo(defaultValue = "''") val questionKey: String,
    @ColumnInfo(defaultValue = "''") val projectId: String = ""
)

@Entity(tableName = "conversations", indices = [Index(value = ["updatedAt"])])
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val archived: Boolean = false,
    val pinned: Boolean = false,
    val projectId: String? = null
)


@Entity(tableName = "sidra_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long
)


@Entity(tableName = "agent_runs", indices = [Index(value = ["status", "updatedAt"]), Index(value = ["projectId"])])
data class AgentRunEntity(
    @PrimaryKey val id: String,
    val goal: String,
    val projectId: String? = null,
    val conversationId: String? = null,
    val status: String = "queued",
    val planJson: String = "[]",
    val currentStep: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val error: String? = null
)

@Entity(tableName = "agent_steps", indices = [Index(value = ["runId", "ordinal"], unique = true)])
data class AgentStepEntity(
    @PrimaryKey val id: String,
    val runId: String,
    val ordinal: Int,
    val title: String,
    val instruction: String,
    val toolName: String? = null,
    val status: String = "queued",
    val inputJson: String = "{}",
    val outputJson: String? = null,
    val requiresApproval: Boolean = false,
    val approvedAt: Long? = null,
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val error: String? = null
)

@Entity(tableName = "agent_audit_events", indices = [Index(value = ["runId", "createdAt"]), Index(value = ["projectId", "createdAt"])])
data class AgentAuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val runId: String? = null,
    val projectId: String? = null,
    val eventType: String,
    val summary: String,
    val payloadJson: String = "{}",
    val createdAt: Long
)

@Entity(tableName = "project_memories", indices = [Index(value = ["projectId", "memoryKey"], unique = true), Index(value = ["projectId", "updatedAt"])])
data class ProjectMemoryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val memoryKey: String,
    val memoryValue: String,
    val source: String,
    val confidence: Float = 1f,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "knowledge_chunks", indices = [Index(value = ["projectId", "documentId", "ordinal"], unique = true), Index(value = ["projectId", "createdAt"])])
data class KnowledgeChunkEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val projectId: String,
    val sourceName: String,
    val pageNumber: Int? = null,
    val ordinal: Int,
    val text: String,
    val tokenCount: Int,
    val createdAt: Long
)

@Dao
interface SidraDao {
    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    suspend fun allMessages(): List<MessageEntity>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC, id ASC")
    suspend fun messagesForConversation(conversationId: String): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("UPDATE chat_messages SET replyToMessageId = :replyId WHERE id = :messageId")
    suspend fun setReplyTo(messageId: Long, replyId: Long?)

    @Query("UPDATE chat_messages SET text = :text, editedAt = :editedAt WHERE id = :id")
    suspend fun editMessage(id: Long, text: String, editedAt: Long)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId AND id >= :fromId")
    suspend fun deleteMessagesFrom(conversationId: String, fromId: Long)

    @Query("UPDATE chat_messages SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE chat_messages SET feedback = :feedback WHERE id = :id")
    suspend fun setFeedback(id: Long, feedback: Int)

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun clearMessages(conversationId: String)

    @Query("SELECT * FROM knowledge_pairs ORDER BY id ASC")
    suspend fun allKnowledge(): List<KnowledgeEntity>

    @Query("SELECT COUNT(*) FROM knowledge_pairs")
    fun observeKnowledgeCount(): Flow<Int>

    @Query("SELECT * FROM knowledge_pairs WHERE projectId = '' OR projectId = :projectId ORDER BY CASE WHEN projectId = :projectId THEN 0 ELSE 1 END, id DESC")
    suspend fun knowledgeForScope(projectId: String): List<KnowledgeEntity>

    @Query("SELECT * FROM knowledge_pairs WHERE (projectId = '' OR projectId = :projectId) AND (:query = '' OR question LIKE '%' || :query || '%' OR answer LIKE '%' || :query || '%' OR source LIKE '%' || :query || '%') ORDER BY CASE WHEN projectId = :projectId THEN 0 ELSE 1 END, id DESC LIMIT 100")
    suspend fun searchKnowledge(projectId: String, query: String): List<KnowledgeEntity>

    @Query("SELECT * FROM knowledge_pairs WHERE projectId = :projectId ORDER BY id ASC")
    suspend fun projectKnowledge(projectId: String): List<KnowledgeEntity>

    @Query("UPDATE knowledge_pairs SET projectId = '' WHERE id = :id")
    suspend fun moveKnowledgeToGlobal(id: Long)

    @Query("SELECT DISTINCT source FROM knowledge_pairs WHERE projectId = '' OR projectId = :projectId")
    suspend fun knowledgeSourcesForScope(projectId: String): List<String>

    @Query("SELECT COUNT(*) FROM knowledge_pairs WHERE projectId = ''")
    suspend fun countKnowledgeNow(): Int

    @Query("SELECT questionKey FROM knowledge_pairs WHERE projectId = ''")
    suspend fun allKnowledgeKeys(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKnowledge(items: List<KnowledgeEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKnowledge(item: KnowledgeEntity): Long

    @Query("UPDATE knowledge_pairs SET question = :question, answer = :answer, questionKey = :questionKey WHERE id = :id")
    suspend fun updateKnowledge(id: Long, question: String, answer: String, questionKey: String)

    @Query("DELETE FROM knowledge_pairs WHERE id = :id")
    suspend fun deleteKnowledge(id: Long)

    @Query("DELETE FROM knowledge_pairs")
    suspend fun clearKnowledge()

    @Query("SELECT DISTINCT source FROM knowledge_pairs")
    suspend fun knowledgeSources(): List<String>

    @Query("SELECT * FROM conversations ORDER BY pinned DESC, updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY createdAt ASC")
    suspend fun allConversations(): List<ConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameConversation(id: String, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET archived = :archived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    @Query("UPDATE conversations SET pinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setConversationPinned(id: String, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE conversations SET projectId = :projectId WHERE id = :id")
    suspend fun moveConversationToProject(id: String, projectId: String?)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    @Query("DELETE FROM chat_messages WHERE conversationId = :id")
    suspend fun deleteConversationMessages(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("SELECT * FROM sidra_projects ORDER BY createdAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM sidra_projects ORDER BY createdAt ASC")
    suspend fun allProjects(): List<ProjectEntity>

    @Query("DELETE FROM sidra_projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("UPDATE conversations SET projectId = NULL WHERE projectId = :projectId")
    suspend fun detachProject(projectId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgentRun(run: AgentRunEntity)

    @Query("SELECT * FROM agent_runs WHERE id = :runId LIMIT 1")
    suspend fun getAgentRun(runId: String): AgentRunEntity?

    @Query("SELECT * FROM agent_runs ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun recentAgentRuns(limit: Int = 50): List<AgentRunEntity>

    @Query("SELECT * FROM agent_runs WHERE status IN ('queued','running','waiting_approval') ORDER BY createdAt ASC")
    suspend fun resumableAgentRuns(): List<AgentRunEntity>

    @Query("UPDATE agent_runs SET status = :status, currentStep = :currentStep, updatedAt = :updatedAt, error = :error WHERE id = :runId")
    suspend fun updateAgentRunState(runId: String, status: String, currentStep: Int, updatedAt: Long, error: String? = null)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgentSteps(steps: List<AgentStepEntity>)

    @Query("SELECT * FROM agent_steps WHERE runId = :runId ORDER BY ordinal ASC")
    suspend fun agentSteps(runId: String): List<AgentStepEntity>

    @Query("SELECT * FROM agent_steps WHERE id = :stepId LIMIT 1")
    suspend fun getAgentStep(stepId: String): AgentStepEntity?

    @Query("UPDATE agent_steps SET status = :status, outputJson = :outputJson, startedAt = :startedAt, completedAt = :completedAt, error = :error WHERE id = :stepId")
    suspend fun updateAgentStep(stepId: String, status: String, outputJson: String?, startedAt: Long?, completedAt: Long?, error: String? = null)

    @Query("UPDATE agent_steps SET status = 'approved', approvedAt = :approvedAt WHERE id = :stepId AND status = 'waiting_approval'")
    suspend fun approveAgentStep(stepId: String, approvedAt: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditEvent(event: AgentAuditEventEntity)

    @Query("SELECT * FROM agent_audit_events WHERE (:runId IS NULL OR runId = :runId) AND (:projectId IS NULL OR projectId = :projectId) ORDER BY createdAt DESC LIMIT :limit")
    suspend fun auditEvents(runId: String?, projectId: String?, limit: Int = 200): List<AgentAuditEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjectMemory(memory: ProjectMemoryEntity)

    @Query("SELECT * FROM project_memories WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun projectMemories(projectId: String): List<ProjectMemoryEntity>

    @Query("SELECT * FROM project_memories WHERE projectId = :projectId AND memoryKey = :key LIMIT 1")
    suspend fun projectMemory(projectId: String, key: String): ProjectMemoryEntity?

    @Query("DELETE FROM project_memories WHERE projectId = :projectId AND memoryKey = :key")
    suspend fun deleteProjectMemory(projectId: String, key: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKnowledgeChunks(chunks: List<KnowledgeChunkEntity>)

    @Query("SELECT * FROM knowledge_chunks WHERE projectId = :projectId OR projectId = '' ORDER BY createdAt DESC")
    suspend fun knowledgeChunksForScope(projectId: String): List<KnowledgeChunkEntity>

    @Query("DELETE FROM knowledge_chunks WHERE documentId = :documentId AND projectId = :projectId")
    suspend fun deleteKnowledgeDocumentChunks(documentId: String, projectId: String)

}

@Database(
    entities = [MessageEntity::class, KnowledgeEntity::class, ConversationEntity::class, ProjectEntity::class, AgentRunEntity::class, AgentStepEntity::class, AgentAuditEventEntity::class, ProjectMemoryEntity::class, KnowledgeChunkEntity::class],
    version = 7,
    exportSchema = false
)
abstract class SidraDatabase : RoomDatabase() {
    abstract fun dao(): SidraDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN conversationId TEXT NOT NULL DEFAULT 'default'")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN editedAt INTEGER")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN replyToMessageId INTEGER")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN attachmentUri TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chat_messages_conversationId_timestamp ON chat_messages(conversationId, timestamp)")
                db.execSQL("CREATE TABLE IF NOT EXISTS conversations (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, archived INTEGER NOT NULL, pinned INTEGER NOT NULL, projectId TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_conversations_updatedAt ON conversations(updatedAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS sidra_projects (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                val now = System.currentTimeMillis()
                db.execSQL("INSERT OR IGNORE INTO conversations(id,title,createdAt,updatedAt,archived,pinned,projectId) VALUES('default','محادثة قديمة',$now,$now,0,1,NULL)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(knowledge_pairs)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) if (nameIndex >= 0) columns += cursor.getString(nameIndex)
                }
                if ("questionKey" !in columns) {
                    db.execSQL("ALTER TABLE knowledge_pairs ADD COLUMN questionKey TEXT NOT NULL DEFAULT ''")
                    db.execSQL("UPDATE knowledge_pairs SET questionKey = lower(trim(question))")
                    db.execSQL("UPDATE knowledge_pairs SET questionKey = questionKey || '#' || id WHERE questionKey IN (SELECT questionKey FROM knowledge_pairs GROUP BY questionKey HAVING COUNT(*) > 1)")
                } else {
                    db.execSQL("UPDATE knowledge_pairs SET questionKey = lower(trim(question)) || '#' || id WHERE questionKey IS NULL OR trim(questionKey) = ''")
                    db.execSQL("UPDATE knowledge_pairs SET questionKey = questionKey || '#' || id WHERE questionKey IN (SELECT questionKey FROM knowledge_pairs GROUP BY questionKey HAVING COUNT(*) > 1)")
                }
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_knowledge_pairs_questionKey ON knowledge_pairs(questionKey)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS sidra_reminders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, triggerAt INTEGER NOT NULL, createdAt INTEGER NOT NULL, completed INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sidra_reminders_triggerAt ON sidra_reminders(triggerAt)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS sidra_reminders")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE knowledge_pairs ADD COLUMN projectId TEXT NOT NULL DEFAULT ''")
                db.execSQL("DROP INDEX IF EXISTS index_knowledge_pairs_questionKey")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_knowledge_pairs_projectId_questionKey ON knowledge_pairs(projectId, questionKey)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS agent_runs (id TEXT NOT NULL PRIMARY KEY, goal TEXT NOT NULL, projectId TEXT, conversationId TEXT, status TEXT NOT NULL, planJson TEXT NOT NULL, currentStep INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, error TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_agent_runs_status_updatedAt ON agent_runs(status, updatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_agent_runs_projectId ON agent_runs(projectId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS agent_steps (id TEXT NOT NULL PRIMARY KEY, runId TEXT NOT NULL, ordinal INTEGER NOT NULL, title TEXT NOT NULL, instruction TEXT NOT NULL, toolName TEXT, status TEXT NOT NULL, inputJson TEXT NOT NULL, outputJson TEXT, requiresApproval INTEGER NOT NULL, approvedAt INTEGER, startedAt INTEGER, completedAt INTEGER, error TEXT)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_agent_steps_runId_ordinal ON agent_steps(runId, ordinal)")
                db.execSQL("CREATE TABLE IF NOT EXISTS agent_audit_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, runId TEXT, projectId TEXT, eventType TEXT NOT NULL, summary TEXT NOT NULL, payloadJson TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_agent_audit_events_runId_createdAt ON agent_audit_events(runId, createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_agent_audit_events_projectId_createdAt ON agent_audit_events(projectId, createdAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS project_memories (id TEXT NOT NULL PRIMARY KEY, projectId TEXT NOT NULL, memoryKey TEXT NOT NULL, memoryValue TEXT NOT NULL, source TEXT NOT NULL, confidence REAL NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_project_memories_projectId_memoryKey ON project_memories(projectId, memoryKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_project_memories_projectId_updatedAt ON project_memories(projectId, updatedAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS knowledge_chunks (id TEXT NOT NULL PRIMARY KEY, documentId TEXT NOT NULL, projectId TEXT NOT NULL, sourceName TEXT NOT NULL, pageNumber INTEGER, ordinal INTEGER NOT NULL, text TEXT NOT NULL, tokenCount INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_knowledge_chunks_projectId_documentId_ordinal ON knowledge_chunks(projectId, documentId, ordinal)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_knowledge_chunks_projectId_createdAt ON knowledge_chunks(projectId, createdAt)")
            }
        }

        @Volatile private var INSTANCE: SidraDatabase? = null

        fun get(context: Context): SidraDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                SidraDatabase::class.java,
                "sidra_fox.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build().also { INSTANCE = it }
        }
    }
}
