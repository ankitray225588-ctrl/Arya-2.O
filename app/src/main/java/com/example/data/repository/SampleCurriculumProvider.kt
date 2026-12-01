package com.example.data.repository

import com.example.data.model.Chapter
import com.example.data.model.MockTest
import com.example.data.model.MockTestQuestion
import com.example.data.model.QuestionItem
import com.example.data.model.StudyNote
import com.example.data.model.Subject
import com.example.data.model.VideoLesson

data class SampleCatalogBundle(
    val subjects: List<Subject>,
    val chapters: List<Chapter>,
    val notes: List<StudyNote>,
    val videos: List<VideoLesson>,
    val questions: List<QuestionItem>,
    val mockTests: List<MockTest>,
    val mockTestQuestions: Map<String, List<MockTestQuestion>>
)

/**
 * Original sample educational content for Classes 1–12 across CBSE and Bihar Board
 * in English and Hindi. Administrators can edit or replace all items in Firestore.
 */
object SampleCurriculumProvider {

    private const val SAMPLE_VIDEO_STREAM_1 =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    private const val SAMPLE_VIDEO_STREAM_2 =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"
    private const val SAMPLE_VIDEO_STREAM_3 =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4"

    fun buildBundle(): SampleCatalogBundle {
        val subjects = mutableListOf<Subject>()
        val chapters = mutableListOf<Chapter>()
        val notes = mutableListOf<StudyNote>()
        val videos = mutableListOf<VideoLesson>()
        val questions = mutableListOf<QuestionItem>()
        val mockTests = mutableListOf<MockTest>()
        val testQuestionsMap = mutableMapOf<String, List<MockTestQuestion>>()

        for (cls in 1..12) {
            val classSubjects = subjectsForClass(cls)
            classSubjects.forEachIndexed { idx, spec ->
                val subjectId = "sample_subj_c${cls}_${spec.slug}"
                subjects += Subject(
                    id = subjectId,
                    classNumber = cls,
                    board = spec.board,
                    name = spec.name,
                    nameHindi = spec.nameHindi,
                    description = "Class $cls ${spec.name} original sample lessons, notes, and practice sets.",
                    iconKey = spec.iconKey,
                    popular = idx < 3,
                    published = true
                )

                // Create 2 rich chapters per subject
                spec.chapters.forEachIndexed { chIdx, chapSpec ->
                    val chNum = chIdx + 1
                    val chapterId = "sample_chap_c${cls}_${spec.slug}_$chNum"
                    val isPremiumChapter = chNum == 2 && cls >= 6
                    chapters += Chapter(
                        id = chapterId,
                        subjectId = subjectId,
                        classNumber = cls,
                        board = spec.board,
                        chapterNumber = chNum,
                        title = chapSpec.title,
                        titleHindi = chapSpec.titleHindi,
                        summary = chapSpec.summary,
                        topics = chapSpec.topics,
                        premium = isPremiumChapter,
                        published = true
                    )

                    // English Note
                    notes += StudyNote(
                        id = "sample_note_en_c${cls}_${spec.slug}_$chNum",
                        subjectId = subjectId,
                        chapterId = chapterId,
                        subjectName = spec.name,
                        chapterTitle = chapSpec.title,
                        classNumber = cls,
                        board = spec.board,
                        language = "English",
                        title = "Class $cls ${spec.name}: ${chapSpec.title} (Sample Notes)",
                        summary = chapSpec.enSummary,
                        keyPoints = chapSpec.enKeyPoints,
                        shortAnswers = chapSpec.enShortAnswers,
                        longAnswers = chapSpec.enLongAnswers,
                        importantQuestions = chapSpec.enImportantQuestions,
                        premium = isPremiumChapter,
                        published = true
                    )

                    // Hindi Note
                    notes += StudyNote(
                        id = "sample_note_hi_c${cls}_${spec.slug}_$chNum",
                        subjectId = subjectId,
                        chapterId = chapterId,
                        subjectName = spec.nameHindi,
                        chapterTitle = chapSpec.titleHindi,
                        classNumber = cls,
                        board = spec.board,
                        language = "Hindi",
                        title = "कक्षा $cls ${spec.nameHindi}: ${chapSpec.titleHindi} (सैंपल नोट्स)",
                        summary = chapSpec.hiSummary,
                        keyPoints = chapSpec.hiKeyPoints,
                        shortAnswers = chapSpec.hiShortAnswers,
                        longAnswers = chapSpec.hiLongAnswers,
                        importantQuestions = chapSpec.hiImportantQuestions,
                        premium = isPremiumChapter,
                        published = true
                    )

                    // Video Lecture (English & Hindi)
                    val stream = when ((cls + chIdx) % 3) {
                        0 -> SAMPLE_VIDEO_STREAM_1
                        1 -> SAMPLE_VIDEO_STREAM_2
                        else -> SAMPLE_VIDEO_STREAM_3
                    }
                    videos += VideoLesson(
                        id = "sample_vid_en_c${cls}_${spec.slug}_$chNum",
                        subjectId = subjectId,
                        chapterId = chapterId,
                        subjectName = spec.name,
                        chapterTitle = chapSpec.title,
                        classNumber = cls,
                        board = spec.board,
                        language = "English",
                        title = "${chapSpec.title} — Concept Walkthrough",
                        instructorName = spec.instructor,
                        description = "Visual concept explanation for Class $cls ${spec.name}: ${chapSpec.title}.",
                        videoUrl = stream,
                        durationSeconds = 180 + (chNum * 60),
                        premium = isPremiumChapter,
                        published = true
                    )
                    videos += VideoLesson(
                        id = "sample_vid_hi_c${cls}_${spec.slug}_$chNum",
                        subjectId = subjectId,
                        chapterId = chapterId,
                        subjectName = spec.nameHindi,
                        chapterTitle = chapSpec.titleHindi,
                        classNumber = cls,
                        board = spec.board,
                        language = "Hindi",
                        title = "${chapSpec.titleHindi} — सरल व्याख्या",
                        instructorName = spec.instructor,
                        description = "कक्षा $cls ${spec.nameHindi} के अध्याय '${chapSpec.titleHindi}' की मुख्य अवधारणाएँ।",
                        videoUrl = stream,
                        durationSeconds = 210 + (chNum * 45),
                        premium = isPremiumChapter,
                        published = true
                    )

                    // Question Bank items (MCQ + SHORT + LONG) for Chapter 1 (plus extra for Chapter 2)
                    questions += chapSpec.sampleQuestions.mapIndexed { qIdx, q ->
                        QuestionItem(
                            id = "sample_q_c${cls}_${spec.slug}_${chNum}_$qIdx",
                            subjectId = subjectId,
                            chapterId = chapterId,
                            subjectName = spec.name,
                            classNumber = cls,
                            board = spec.board,
                            language = q.language,
                            questionType = q.type,
                            questionText = q.text,
                            options = q.options,
                            correctOptionIndex = q.correctIndex,
                            modelAnswer = q.modelAnswer,
                            explanation = q.explanation,
                            difficulty = q.difficulty,
                            premium = isPremiumChapter && qIdx > 0,
                            published = true
                        )
                    }
                }

                // Create 1 Free + 1 Premium Mock Test for core subjects per class (or at least 2 tests per class)
                if (idx < 3) {
                    val freeTestId = "sample_test_c${cls}_${spec.slug}_free"
                    val testQuestions = buildTestQuestions(cls, spec.name, spec.slug)
                    mockTests += MockTest(
                        id = freeTestId,
                        subjectId = subjectId,
                        subjectName = spec.name,
                        classNumber = cls,
                        board = "Both",
                        language = "English",
                        title = "Class $cls ${spec.name} Practice Test",
                        description = "Original sample timed assessment covering core Class $cls ${spec.name} concepts.",
                        durationMinutes = 10,
                        questionCount = testQuestions.size,
                        premium = false,
                        published = true
                    )
                    testQuestionsMap[freeTestId] = testQuestions

                    if (idx == 0) {
                        val premTestId = "sample_test_c${cls}_${spec.slug}_prem"
                        val premQuestions = buildTestQuestions(cls, "${spec.name} Mastery", spec.slug, offset = 2)
                        mockTests += MockTest(
                            id = premTestId,
                            subjectId = subjectId,
                            subjectName = spec.name,
                            classNumber = cls,
                            board = "Both",
                            language = "English",
                            title = "Class $cls ${spec.name} Full Merit Mock",
                            description = "Extended sample exam with analytical problems for CBSE & Bihar Board practice.",
                            durationMinutes = 15,
                            questionCount = premQuestions.size,
                            premium = true,
                            published = true
                        )
                        testQuestionsMap[premTestId] = premQuestions
                    }
                }
            }
        }

        return SampleCatalogBundle(
            subjects = subjects,
            chapters = chapters,
            notes = notes,
            videos = videos,
            questions = questions,
            mockTests = mockTests,
            mockTestQuestions = testQuestionsMap
        )
    }

    private data class QSeed(
        val language: String,
        val type: String,
        val text: String,
        val options: List<String>,
        val correctIndex: Int,
        val modelAnswer: String,
        val explanation: String,
        val difficulty: String
    )

    private data class ChapSeed(
        val title: String,
        val titleHindi: String,
        val summary: String,
        val topics: List<String>,
        val enSummary: String,
        val enKeyPoints: List<String>,
        val enShortAnswers: List<String>,
        val enLongAnswers: List<String>,
        val enImportantQuestions: List<String>,
        val hiSummary: String,
        val hiKeyPoints: List<String>,
        val hiShortAnswers: List<String>,
        val hiLongAnswers: List<String>,
        val hiImportantQuestions: List<String>,
        val sampleQuestions: List<QSeed>
    )

    private data class SubjSeed(
        val slug: String,
        val name: String,
        val nameHindi: String,
        val iconKey: String,
        val board: String,
        val instructor: String,
        val chapters: List<ChapSeed>
    )

    private fun subjectsForClass(cls: Int): List<SubjSeed> {
        return when {
            cls <= 5 -> listOf(
                makeSubject(cls, "math", "Mathematics", "गणित", "math", "Both", "Ananya Verma"),
                makeSubject(cls, "science", "EVS & Science", "पर्यावरण एवं विज्ञान", "science", "Both", "Rohan Mishra"),
                makeSubject(cls, "english", "English", "अंग्रेजी", "english", "Both", "Meera Nair"),
                makeSubject(cls, "hindi", "Hindi", "हिन्दी", "hindi", "Both", "Dr. Kavita Tiwari")
            )
            cls <= 10 -> listOf(
                makeSubject(cls, "math", "Mathematics", "गणित", "math", "Both", "Vikram Singh"),
                makeSubject(cls, "science", "Science", "विज्ञान", "science", "Both", "Dr. Priya Jha"),
                makeSubject(cls, "social", "Social Science", "सामाजिक विज्ञान", "social", "Both", "Amitabh Das"),
                makeSubject(cls, "english", "English", "अंग्रेजी", "english", "Both", "Meera Nair"),
                makeSubject(cls, "hindi", "Hindi", "हिन्दी", "hindi", "Both", "Dr. Kavita Tiwari"),
                makeSubject(cls, "sanskrit", "Sanskrit", "संस्कृत", "hindi", "Bihar Board", "Acharya Dev")
            )
            else -> listOf(
                makeSubject(cls, "math", "Mathematics", "गणित", "math", "Both", "Prof. Arvind Kumar"),
                makeSubject(cls, "physics", "Physics", "भौतिक विज्ञान", "physics", "Both", "Dr. S. K. Pandey"),
                makeSubject(cls, "chemistry", "Chemistry", "रसायन विज्ञान", "chemistry", "Both", "Neha Sinha"),
                makeSubject(cls, "biology", "Biology", "जीव विज्ञान", "biology", "Both", "Dr. Ritu Sharma"),
                makeSubject(cls, "english", "English", "अंग्रेजी", "english", "Both", "Meera Nair"),
                makeSubject(cls, "hindi", "Hindi", "हिन्दी", "hindi", "Bihar Board", "Dr. Kavita Tiwari")
            )
        }
    }

    private fun makeSubject(
        cls: Int,
        slug: String,
        name: String,
        nameHindi: String,
        iconKey: String,
        board: String,
        instructor: String
    ): SubjSeed {
        val chap1 = when (slug) {
            "math" -> ChapSeed(
                title = if (cls <= 5) "Number Sense & Place Value" else if (cls <= 10) "Real Numbers & Algebraic Identities" else "Relations, Functions & Matrices",
                titleHindi = if (cls <= 5) "संख्या ज्ञान और स्थानीय मान" else if (cls <= 10) "वास्तविक संख्याएँ और बीजीय सूत्र" else "संबंध, फलन एवं आव्यूह",
                summary = "Core foundational number properties, step-by-step operations, and problem-solving rules for Class $cls.",
                topics = listOf("Core Definitions", "Worked Examples", "Formula Sheet", "Practice Drills"),
                enSummary = "This original sample chapter note builds intuition around Class $cls $name concepts using clear steps, properties, and verified examples.",
                enKeyPoints = listOf(
                    "Identify given values and target unknown quantities before applying any formula.",
                    "Check units, signs, and boundary conditions in multi-step calculations.",
                    "Use inverse operations to verify final answers quickly during exams."
                ),
                enShortAnswers = listOf(
                    "Q: What is the identity element for addition? Ans: 0, because a + 0 = a for every real number.",
                    "Q: Why do we factorize algebraic expressions? Ans: Factorization simplifies equations and reveals roots."
                ),
                enLongAnswers = listOf(
                    "Step-by-step method: Write the standard form, identify coefficients, simplify common factors, and verify the solution by substituting back into the original equation."
                ),
                enImportantQuestions = listOf(
                    "State and illustrate the distributive property with two numerical examples.",
                    "Solve a 2-step word problem and verify your result."
                ),
                hiSummary = "यह मूल सैंपल अध्याय कक्षा $cls गणित की मुख्य अवधारणाओं को सरल उदाहरणों और चरण-दर-चरण हल के साथ समझाता है।",
                hiKeyPoints = listOf(
                    "प्रश्न हल करने से पहले दी गई संख्याओं और ज्ञात किए जाने वाले मान को स्पष्ट लिखें।",
                    "समीकरण के दोनों पक्षों को संतुलित रखते हुए गणना करें।",
                    "अंतिम उत्तर को पुनः समीकरण में रखकर सत्यापित करें।"
                ),
                hiShortAnswers = listOf(
                    "प्र: योग का तत्समक अवयव क्या है? उ: शून्य (0), क्योंकि किसी भी संख्या में 0 जोड़ने पर मान नहीं बदलता।"
                ),
                hiLongAnswers = listOf(
                    "विस्तृत विधि: पहले मानक रूप लिखें, उभयनिष्ठ गुणनखंड निकालें और प्राप्त उत्तर की जाँच करें।"
                ),
                hiImportantQuestions = listOf(
                    "वितरण नियम को दो उदाहरणों सहित समझाइए।"
                ),
                sampleQuestions = listOf(
                    QSeed("English", "MCQ", "Which number is the multiplicative identity for integers?", listOf("0", "1", "-1", "10"), 1, "", "Multiplying any integer by 1 leaves it unchanged.", "Easy"),
                    QSeed("English", "MCQ", "If 3x + 6 = 21, what is the value of x?", listOf("3", "4", "5", "7"), 2, "", "3x = 21 - 6 = 15, therefore x = 15 / 3 = 5.", "Medium"),
                    QSeed("English", "SHORT", "Explain the difference between an equation and an identity.", emptyList(), 0, "An equation holds true only for specific values of variables, whereas an identity holds true for all valid values.", "Check by substituting two different numbers.", "Medium"),
                    QSeed("Hindi", "MCQ", "यदि 2x + 4 = 14 हो, तो x का मान क्या होगा?", listOf("3", "4", "5", "6"), 2, "", "2x = 14 - 4 = 10, अतः x = 5।", "Easy")
                )
            )
            "science", "physics", "chemistry", "biology" -> ChapSeed(
                title = if (cls <= 5) "Living World & Our Surroundings" else if (slug == "chemistry") "Chemical Reactions & Atomic Structure" else if (slug == "biology") "Cell Structure & Life Processes" else "Motion, Light & Energy Principles",
                titleHindi = if (cls <= 5) "सजीव जगत और हमारा पर्यावरण" else if (slug == "chemistry") "रासायनिक अभिक्रियाएँ एवं परमाणु संरचना" else if (slug == "biology") "कोशिका संरचना एवं जैव प्रक्रम" else "गति, प्रकाश एवं ऊर्जा के सिद्धांत",
                summary = "Observation-driven scientific laws, everyday phenomena, and labeled concepts for Class $cls.",
                topics = listOf("Scientific Principles", "Real-Life Applications", "Balanced Equations & Units", "Diagram Notes"),
                enSummary = "Explore core $name laws for Class $cls with structured definitions, SI units, and practical everyday illustrations.",
                enKeyPoints = listOf(
                    "Always include standard SI units when expressing physical quantities.",
                    "Conservation laws govern mass, energy, and momentum in closed systems.",
                    "Observations and controlled experiments validate scientific hypotheses."
                ),
                enShortAnswers = listOf(
                    "Q: Why are SI units used worldwide? Ans: They provide a uniform standard for scientific measurement.",
                    "Q: What is a balanced chemical/physical system? Ans: A system where net input and output quantities remain conserved."
                ),
                enLongAnswers = listOf(
                    "Explain the scientific method: Observation -> Hypothesis -> Controlled Experiment -> Data Analysis -> Conclusion, illustrated with a classroom experiment."
                ),
                enImportantQuestions = listOf(
                    "Define SI units and list three fundamental units.",
                    "Explain one everyday example of energy transformation."
                ),
                hiSummary = "कक्षा $cls के लिए विज्ञान के मूल सिद्धांतों, SI मात्रकों और दैनिक जीवन के उदाहरणों का सरल संकलन।",
                hiKeyPoints = listOf(
                    "भौतिक राशियों के साथ हमेशा मानक SI मात्रक लिखें।",
                    "संरक्षण के नियमों के अनुसार ऊर्जा और द्रव्यमान का कुल मान स्थिर रहता है।"
                ),
                hiShortAnswers = listOf(
                    "प्र: SI मात्रक क्यों आवश्यक हैं? उ: यह पूरे विश्व में मापन की एकसमान प्रणाली प्रदान करता है।"
                ),
                hiLongAnswers = listOf(
                    "वैज्ञानिक विधि के प्रमुख चरण: अवलोकन, परिकल्पना, प्रयोग, विश्लेषण और निष्कर्ष।"
                ),
                hiImportantQuestions = listOf(
                    "ऊर्जा रूपांतरण के दो व्यावहारिक उदाहरण लिखिए।"
                ),
                sampleQuestions = listOf(
                    QSeed("English", "MCQ", "What is the SI unit of speed?", listOf("km/h", "m/s", "m/s²", "cm/min"), 1, "", "Distance in metres divided by time in seconds gives m/s.", "Easy"),
                    QSeed("English", "MCQ", "Which organelle is commonly known as the powerhouse of the cell?", listOf("Nucleus", "Ribosome", "Mitochondria", "Golgi body"), 2, "", "Mitochondria generate ATP used as cellular energy.", "Easy"),
                    QSeed("English", "LONG", "Describe how energy changes form when a pendulum swings back and forth.", emptyList(), 0, "At the highest point, energy is purely potential; at the lowest point, it converts into kinetic energy; total mechanical energy remains conserved ignoring air resistance.", "Focus on potential vs kinetic conversion.", "Hard")
                )
            )
            else -> ChapSeed(
                title = "Core Comprehension, Grammar & Writing",
                titleHindi = "मुख्य बोध, व्याकरण एवं लेखन कौशल",
                summary = "Structured reading comprehension, grammar accuracy, and effective essay/paragraph writing for Class $cls.",
                topics = listOf("Reading Skills", "Grammar Rules", "Structured Writing", "Vocabulary Builder"),
                enSummary = "Develop strong reading comprehension, grammatical accuracy, and concise written expression for Class $cls $name.",
                enKeyPoints = listOf(
                    "Read the passage once for theme and a second time for supporting details.",
                    "Maintain subject-verb agreement and consistent tense throughout paragraphs.",
                    "Organize formal answers into Introduction, Key Points, and Conclusion."
                ),
                enShortAnswers = listOf(
                    "Q: What makes a paragraph cohesive? Ans: A clear topic sentence supported by logically linked sentences."
                ),
                enLongAnswers = listOf(
                    "Framework for formal writing: State the purpose clearly in the opening line, present 2–3 supporting arguments in the body, and conclude politely."
                ),
                enImportantQuestions = listOf(
                    "Write a structured paragraph on the importance of daily reading habits."
                ),
                hiSummary = "कक्षा $cls $name के लिए पठन बोध, व्याकरण के नियम और प्रभावी लेखन शैली के मुख्य बिंदु।",
                hiKeyPoints = listOf(
                    "अनुच्छेद का उत्तर लिखते समय मुख्य विचार को स्पष्ट शब्दों में व्यक्त करें।",
                    "वाक्य रचना में कर्ता, कर्म और क्रिया का सही तालमेल रखें।"
                ),
                hiShortAnswers = listOf(
                    "प्र: संक्षेपण लेखन का मुख्य उद्देश्य क्या है? उ: मूल भाव को कम शब्दों में स्पष्ट रूप से प्रस्तुत करना।"
                ),
                hiLongAnswers = listOf(
                    "औपचारिक पत्र या निबंध में प्रस्तावना, मुख्य विषय-वस्तु और निष्कर्ष का क्रम बनाए रखें।"
                ),
                hiImportantQuestions = listOf(
                    "नियमित अध्ययन के महत्व पर एक संक्षिप्त अनुच्छेद लिखिए।"
                ),
                sampleQuestions = listOf(
                    QSeed("English", "MCQ", "Which sentence uses the correct subject-verb agreement?", listOf("Each of the students are ready.", "Each of the students is ready.", "Each students is ready.", "Each of student are ready."), 1, "", "'Each' is singular and takes the singular verb 'is'.", "Easy"),
                    QSeed("Hindi", "MCQ", "'विद्यालय' शब्द में कौन-सी संधि है?", listOf("गुण संधि", "दीर्घ स्वर संधि", "यण संधि", "व्यंजन संधि"), 1, "", "विद्या + आलय = विद्यालय (आ + आ = आ, दीर्घ स्वर संधि)।", "Medium")
                )
            )
        }

        val chap2 = ChapSeed(
            title = "Applied Problem Solving & Board Revision",
            titleHindi = "व्यावहारिक प्रश्न अभ्यास एवं परीक्षा पुनरावृत्ति",
            summary = "Focused revision guide with analytical questions and exam-style answer framing for Class $cls $name.",
            topics = listOf("Exam Strategy", "Common Mistakes", "High-Yield Summary", "Mixed Practice"),
            enSummary = "Deepen your mastery of Class $cls $name with application-level concepts, mistake checklists, and concise board-ready revision notes.",
            enKeyPoints = listOf(
                "Underline keywords in the question before drafting your answer.",
                "Highlight formulas, definitions, or key dates for quick examiner scanning.",
                "Allocate the final 10 minutes of an exam to verify calculations and spelling."
            ),
            enShortAnswers = listOf(
                "Q: How should you structure a 2-mark answer? Ans: Write 2 crisp points or 1 definition with a relevant example."
            ),
            enLongAnswers = listOf(
                "Comprehensive revision strategy: Break chapters into concept maps, practice mixed-topic sets under timed conditions, and review incorrect responses."
            ),
            enImportantQuestions = listOf(
                "List three common mistakes students make in timed tests and how to avoid them."
            ),
            hiSummary = "कक्षा $cls $name की परीक्षा तैयारी के लिए विश्लेषणात्मक प्रश्न, समय प्रबंधन और त्वरित पुनरावृत्ति नोट्स।",
            hiKeyPoints = listOf(
                "प्रश्न के मुख्य शब्दों को रेखांकित करके सटीक उत्तर लिखें।",
                "सूत्रों और प्रमुख बिंदुओं को अलग पंक्ति में स्पष्ट दिखाएँ।"
            ),
            hiShortAnswers = listOf(
                "प्र: 2 अंकों के प्रश्न का आदर्श उत्तर कैसा होना चाहिए? उ: सटीक परिभाषा और एक उपयुक्त उदाहरण सहित 2-3 पंक्तियों में।"
            ),
            hiLongAnswers = listOf(
                "पुनरावृत्ति योजना: प्रत्येक अध्याय के मुख्य बिंदुओं का चार्ट बनाएं और समयबद्ध मॉक टेस्ट का अभ्यास करें।"
            ),
            hiImportantQuestions = listOf(
                "समयबद्ध परीक्षा में सटीकता बढ़ाने के तीन उपाय बताइए।"
            ),
            sampleQuestions = listOf(
                QSeed("English", "MCQ", "Which habit improves accuracy most during timed mock exams?", listOf("Skipping instructions", "Checking units and re-reading questions", "Guessing every item in 5 seconds", "Leaving easy questions blank"), 1, "", "Carefully reading questions and verifying units prevents avoidable errors.", "Easy"),
                QSeed("English", "SHORT", "Why is reviewing incorrect answers after a mock test important?", emptyList(), 0, "Reviewing mistakes exposes conceptual gaps so you do not repeat the same error in the next assessment.", "Focus on error analysis.", "Medium")
            )
        )

        return SubjSeed(slug, name, nameHindi, iconKey, board, instructor, listOf(chap1, chap2))
    }

    private fun buildTestQuestions(
        cls: Int,
        subjectLabel: String,
        slug: String,
        offset: Int = 0
    ): List<MockTestQuestion> {
        val base = when (slug) {
            "math" -> listOf(
                MockTestQuestion("q1", 0, "Class $cls $subjectLabel: What is the additive inverse of -${7 + cls}?", listOf("${7 + cls}", "-${7 + cls}", "0", "1"), 0, "The additive inverse of -n is +n because (-n) + n = 0."),
                MockTestQuestion("q2", 1, "If a rectangle has length ${4 + offset} cm and breadth ${3 + offset} cm, what is its perimeter?", listOf("${2 * (7 + 2 * offset)} cm", "${(4 + offset) * (3 + offset)} cm", "${7 + 2 * offset} cm", "${14 + offset} cm"), 0, "Perimeter of a rectangle = 2 × (length + breadth)."),
                MockTestQuestion("q3", 2, "Which of the following is a prime number?", listOf("15", "21", "29", "39"), 2, "29 has only two positive divisors: 1 and 29."),
                MockTestQuestion("q4", 3, "What is the value of (10 + 5) × 2 - 6?", listOf("24", "14", "30", "18"), 0, "(15 × 2) - 6 = 30 - 6 = 24."),
                MockTestQuestion("q5", 4, "The sum of all interior angles of a triangle is always:", listOf("90°", "180°", "270°", "360°"), 1, "By triangle angle sum property, interior angles sum to 180°.")
            )
            "science", "physics", "chemistry", "biology" -> listOf(
                MockTestQuestion("q1", 0, "Class $cls $subjectLabel: Which gas is most abundant in Earth's atmosphere?", listOf("Oxygen", "Nitrogen", "Carbon Dioxide", "Argon"), 1, "Earth's atmosphere consists of about 78% nitrogen."),
                MockTestQuestion("q2", 1, "What is the standard SI unit of force?", listOf("Joule", "Watt", "Newton", "Pascal"), 2, "Force is measured in Newton (N)."),
                MockTestQuestion("q3", 2, "Which process converts water vapor directly into liquid droplets on cooling?", listOf("Evaporation", "Condensation", "Sublimation", "Melting"), 1, "Condensation turns gas/vapor into liquid."),
                MockTestQuestion("q4", 3, "Green plants prepare their own food using sunlight in a process called:", listOf("Respiration", "Transpiration", "Photosynthesis", "Fermentation"), 2, "Chlorophyll captures sunlight for photosynthesis."),
                MockTestQuestion("q5", 4, "Which instrument measures electric current in a circuit?", listOf("Voltmeter", "Ammeter", "Barometer", "Thermometer"), 1, "An ammeter connected in series measures electric current.")
            )
            else -> listOf(
                MockTestQuestion("q1", 0, "Class $cls $subjectLabel: Which word is a synonym for 'Concise'?", listOf("Lengthy", "Brief", "Confusing", "Vague"), 1, "'Concise' means brief and clear."),
                MockTestQuestion("q2", 1, "Identify the correct passive voice: 'The student solved the puzzle.'", listOf("The puzzle is solved by the student.", "The puzzle was solved by the student.", "The puzzle solves the student.", "The student was solving the puzzle."), 1, "Simple past active converts to 'was + past participle'."),
                MockTestQuestion("q3", 2, "In a formal paragraph, the sentence that states the main idea is the:", listOf("Closing remark", "Topic sentence", "Footnote", "Appendix"), 1, "The topic sentence introduces the central idea."),
                MockTestQuestion("q4", 3, "Which punctuation mark ends an interrogative sentence?", listOf("Period (.)", "Question mark (?)", "Comma (,)", "Colon (:)"), 1, "Questions end with a question mark."),
                MockTestQuestion("q5", 4, "Choose the correctly spelled word:", listOf("Accomodate", "Accommodate", "Acommodate", "Acomodate"), 1, "Accommodate has double 'c' and double 'm'.")
            )
        }
        return base
    }
}
