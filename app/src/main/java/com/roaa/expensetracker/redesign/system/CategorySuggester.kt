package com.roaa.expensetracker.redesign.system

import android.content.Context
import android.net.ConnectivityManager
import android.util.Log
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.redesign.data.AppData
import com.roaa.expensetracker.redesign.logic.categoryOfPastNotes
import com.roaa.expensetracker.redesign.logic.categoryOfWords
import com.roaa.expensetracker.utilities.Constants.INCOME
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/** A language model that picks one of a few names. */
interface CategoryModel {
    /** Gets it ready, so that the first answer comes faster. */
    suspend fun prepare()

    /** One of [names], or null when there is no model or it does not know. */
    suspend fun choose(note: String, names: List<String>): String?
}

/** Guesses the category of a note. The note never leaves the phone. */
class CategorySuggester @Inject constructor(private val model: CategoryModel) {
    private val oneAtATime = Mutex()
    private var last: Triple<String, List<String>, String>? = null

    suspend fun prepare() = model.prepare()

    /** What the person did before comes first, then the model, then a list of words. Null when none of them is sure. */
    suspend fun suggest(note: String, type: String, data: AppData): CategoryClass? {
        val options = data.categories.filter { it.categoryType == type }
        val past = data.transactions.filter { it.transaction.type == type && it.transaction.note.isNotBlank() }
            .map { it.transaction.note to it.category.categoryId }.filter { (_, id) -> options.any { it.categoryId == id } }
        categoryOfPastNotes(note, past)?.let { id -> return options.first { it.categoryId == id } }
        val name = choose(note, options.map { it.categoryName } - NO_ANSWER) ?: categoryOfWords(note, type == INCOME)
        return options.firstOrNull { it.categoryName == name }
    }

    /** The model takes one question at a time. Asking the same again, as Save does, gives the answer that is there. */
    private suspend fun choose(note: String, names: List<String>): String? = oneAtATime.withLock {
        last?.takeIf { it.first == note && it.second == names }?.third
            ?: model.choose(note, names)?.also { last = Triple(note, names, it) }
    }

    private companion object {
        /** The category for everything else is not a guess. */
        const val NO_ANSWER = "Other"
    }
}

/** Gemini Nano, on the phones that have it. Anything that goes wrong counts as no answer. */
@Singleton
class GeminiNano @Inject constructor(@ApplicationContext private val context: Context) : CategoryModel {
    private val nano by lazy { Generation.getClient() }
    private var isDownloading = false

    override suspend fun prepare() {
        orNull {
            val status = nano.checkStatus()
            Log.i(TAG, "Status $status")
            when (status) {
                FeatureStatus.AVAILABLE -> nano.warmup()
                // The model is large, so mobile data is left alone
                FeatureStatus.DOWNLOADABLE -> if (!isDownloading && !context.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered) {
                    isDownloading = true
                    try {
                        nano.download().collect { Log.i(TAG, "Download: $it") }
                    } finally {
                        isDownloading = false
                    }
                }
            }
        }
    }

    override suspend fun choose(note: String, names: List<String>): String? = orNull {
        if (nano.checkStatus() != FeatureStatus.AVAILABLE) return@orNull null
        val question = "Which category fits this note about money best?\nNote: \"${note.replace('"', ' ')}\"\n" +
            "Categories: ${names.joinToString()}\nAnswer with one name from the list and nothing else. If none fits, answer None."
        val answer = withTimeoutOrNull(MAX_WAIT_MILLIS) {
            nano.generateContent(generateContentRequest(TextPart(question)) { temperature = 0f; maxOutputTokens = MAX_TOKENS })
        }?.candidates?.firstOrNull()?.text?.trim(' ', '\n', '.', '"', '*')
        names.firstOrNull { it.equals(answer, ignoreCase = true) }
    }

    private suspend fun <T> orNull(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "No answer", e)
        null
    }

    private companion object {
        const val TAG = "GeminiNano"
        const val MAX_WAIT_MILLIS = 3_000L
        const val MAX_TOKENS = 16
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CategoryModelModule {
    @Binds abstract fun model(nano: GeminiNano): CategoryModel
}
