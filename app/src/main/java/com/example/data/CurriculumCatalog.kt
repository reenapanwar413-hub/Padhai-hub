package com.example.data

object CurriculumCatalog {
    val classes = listOf("Class 9", "Class 10", "Class 11", "Class 12")
    val boards = listOf("CBSE", "State Board", "ICSE")
    val streams = listOf("General", "Science (PCM)", "Science (PCB)", "Commerce", "Arts")
    val languages = listOf("English", "Hindi", "Hinglish")

    val commonSubjects = listOf(
        "Mathematics",
        "Physics",
        "Chemistry",
        "Biology",
        "Science",
        "Social Science",
        "English",
        "Hindi",
        "Computer Science",
        "Economics",
        "Accountancy"
    )

    data class SyllabusEntry(val subject: String, val chapterTitle: String)

    fun getStarterSyllabus(studentClass: String, stream: String): List<SyllabusEntry> {
        return when (studentClass) {
            "Class 9" -> listOf(
                SyllabusEntry("Mathematics", "Number Systems"),
                SyllabusEntry("Mathematics", "Polynomials"),
                SyllabusEntry("Mathematics", "Linear Equations in Two Variables"),
                SyllabusEntry("Mathematics", "Triangles & Congruence"),
                SyllabusEntry("Science", "Matter in Our Surroundings"),
                SyllabusEntry("Science", "The Fundamental Unit of Life"),
                SyllabusEntry("Science", "Motion & Laws of Motion"),
                SyllabusEntry("Science", "Gravitation"),
                SyllabusEntry("Social Science", "The French Revolution"),
                SyllabusEntry("English", "Beehive Prose & Grammar Essentials")
            )
            "Class 10" -> listOf(
                SyllabusEntry("Mathematics", "Real Numbers & Polynomials"),
                SyllabusEntry("Mathematics", "Quadratic Equations"),
                SyllabusEntry("Mathematics", "Introduction to Trigonometry"),
                SyllabusEntry("Mathematics", "Surface Areas and Volumes"),
                SyllabusEntry("Science", "Chemical Reactions and Equations"),
                SyllabusEntry("Science", "Life Processes"),
                SyllabusEntry("Science", "Light - Reflection and Refraction"),
                SyllabusEntry("Science", "Electricity & Magnetic Effects"),
                SyllabusEntry("Social Science", "Nationalism in India"),
                SyllabusEntry("English", "First Flight & Formal Writing")
            )
            "Class 11" -> when (stream) {
                "Commerce" -> listOf(
                    SyllabusEntry("Accountancy", "Introduction to Accounting"),
                    SyllabusEntry("Accountancy", "Recording of Transactions & Ledger"),
                    SyllabusEntry("Accountancy", "Trial Balance & Bank Reconciliation"),
                    SyllabusEntry("Economics", "Microeconomics: Demand & Supply"),
                    SyllabusEntry("Economics", "Statistics for Economics"),
                    SyllabusEntry("Mathematics", "Sets, Relations and Functions"),
                    SyllabusEntry("Mathematics", "Limits and Derivatives"),
                    SyllabusEntry("English", "Hornbill & Note Making")
                )
                "Arts" -> listOf(
                    SyllabusEntry("Social Science", "Writing and City Life"),
                    SyllabusEntry("Social Science", "Constitution: Why and How?"),
                    SyllabusEntry("Economics", "Indian Economy on the Eve of Independence"),
                    SyllabusEntry("English", "Hornbill Literature & Writing Skills"),
                    SyllabusEntry("Hindi", "Aroh Prose & Poetry Analysis")
                )
                else -> listOf(
                    SyllabusEntry("Physics", "Units and Measurements"),
                    SyllabusEntry("Physics", "Laws of Motion & Work Energy Power"),
                    SyllabusEntry("Physics", "Thermodynamics"),
                    SyllabusEntry("Chemistry", "Structure of Atom"),
                    SyllabusEntry("Chemistry", "Chemical Bonding and Molecular Structure"),
                    SyllabusEntry("Chemistry", "Organic Chemistry: Basic Principles"),
                    if (stream == "Science (PCB)") SyllabusEntry("Biology", "Cell: The Unit of Life")
                    else SyllabusEntry("Mathematics", "Trigonometric Functions"),
                    if (stream == "Science (PCB)") SyllabusEntry("Biology", "Plant Physiology & Photosynthesis")
                    else SyllabusEntry("Mathematics", "Limits and Derivatives"),
                    SyllabusEntry("English", "Hornbill & Unseen Passages")
                )
            }
            else -> when (stream) { // Class 12
                "Commerce" -> listOf(
                    SyllabusEntry("Accountancy", "Accounting for Partnership Firms"),
                    SyllabusEntry("Accountancy", "Company Accounts: Issue of Shares"),
                    SyllabusEntry("Accountancy", "Cash Flow Statement"),
                    SyllabusEntry("Economics", "National Income & Macroeconomics"),
                    SyllabusEntry("Economics", "Money, Banking & Government Budget"),
                    SyllabusEntry("Mathematics", "Matrices and Determinants"),
                    SyllabusEntry("Mathematics", "Integrals & Linear Programming"),
                    SyllabusEntry("English", "Flamingo & Report Writing")
                )
                "Arts" -> listOf(
                    SyllabusEntry("Social Science", "Bricks, Beads and Bones"),
                    SyllabusEntry("Social Science", "Challenges of Nation Building"),
                    SyllabusEntry("Economics", "Macroeconomics & Indian Development"),
                    SyllabusEntry("English", "Flamingo, Vistas & Article Writing"),
                    SyllabusEntry("Hindi", "Aroh Bhag 2 & Rachnatmak Lekhan")
                )
                else -> listOf(
                    SyllabusEntry("Physics", "Electric Charges and Fields"),
                    SyllabusEntry("Physics", "Current Electricity & Magnetism"),
                    SyllabusEntry("Physics", "Ray Optics and Wave Optics"),
                    SyllabusEntry("Chemistry", "Solutions & Electrochemistry"),
                    SyllabusEntry("Chemistry", "Aldehydes, Ketones and Carboxylic Acids"),
                    SyllabusEntry("Chemistry", "Coordination Compounds"),
                    if (stream == "Science (PCB)") SyllabusEntry("Biology", "Molecular Basis of Inheritance")
                    else SyllabusEntry("Mathematics", "Continuity and Differentiability"),
                    if (stream == "Science (PCB)") SyllabusEntry("Biology", "Biotechnology: Principles & Applications")
                    else SyllabusEntry("Mathematics", "Integrals and Differential Equations"),
                    SyllabusEntry("English", "Flamingo & Vistas Revision")
                )
            }
        }
    }
}
