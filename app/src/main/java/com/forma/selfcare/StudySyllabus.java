package com.forma.selfcare;

/** Bundled course topics only. Personal schedules and marks are never bundled. */
final class StudySyllabus {
    static final int[] ORDER = {1, 0, 3, 4, 2};
    static final String[] NAMES = {
        "Mathematics", "Applied Physics", "Technical English",
        "Python Programming", "Systems & AI Essentials"
    };
    static final String[] COVERAGE = {
        "Working checklist · shared Maths IA-2 chapters; SEE additions unconfirmed",
        "Working checklist · shared IA-1 and IA-2 lists; any remaining topics unconfirmed",
        "Working checklist · shared notes, not an official full syllabus",
        "Working checklist · shared lectures through direct recursion",
        "Working checklist · shared Systems and AI syllabus; SEE additions unconfirmed"
    };

    static final String[][] TOPICS = {
        {
            "Lines: slope, intercepts and forms", "Lines: distance, midpoint, parallel and perpendicular lines",
            "Circles: equations, centre and radius", "Circles: chords and tangents",
            "Sequences and series", "Counting 1: sum and product rules, permutations",
            "Counting 2: combinations and counting problems", "Sets and set operations"
        },
        {
            "Sizes in the universe and scales", "Physical quantities, SI units and dimensions",
            "Measurement, uncertainty and errors", "Scalars and vectors", "Vector components and operations",
            "Differentiation and integration for motion", "Position, displacement, speed and velocity",
            "Acceleration and jerk", "Motion graphs", "Relative motion", "Projectile motion",
            "Forces and types", "Newton’s laws of motion", "Frames of reference", "Pseudo forces and inertia",
            "Free-body diagrams", "Friction and its types", "Normal force and coefficient of friction",
            "Multi-dimensional FBDs with friction", "Multi-dimensional Newton’s laws and friction problems",
            "Angular coordinate system", "Radial and tangential vectors",
            "Circular motion: angular displacement and speed", "Circular motion: angular velocity and acceleration",
            "Centripetal and centrifugal effects", "Solving circular-motion problems",
            "Kinetic energy", "Potential energy", "Work done", "Spring force",
            "Conservative and non-conservative forces", "Work–energy theorem",
            "Centre of mass: systems of objects", "Centre of mass: distributed systems",
            "Centre of mass: multi-dimensional objects", "Linear momentum",
            "Conservation of linear momentum", "Momentum conservation in multiple dimensions",
            "Multi-stage momentum conservation", "Rigid-body collisions", "Elastic collisions",
            "Inelastic collisions", "Coefficient of restitution", "Multi-dimensional collisions",
            "Circular versus rotational motion", "Axis of rotation", "Angular position and velocity",
            "Angular acceleration and torque", "Rotational equations of motion", "Rotational motion examples",
            "Moment of inertia: point objects", "Moment of inertia: systems of objects",
            "Moment of inertia: distributed systems", "Moment of inertia: general approach",
            "Parallel axis theorem", "Perpendicular axis theorem", "Bending of bikers", "Angular momentum",
            "Rotational kinetic energy", "Combined rotation and translation",
            "Kinetic energy of rotation and translation; rolling",
            "Introduction to mechanisms", "Rigid bodies, links and joints", "Types of joints",
            "Lower and higher pairs", "Mechanisms versus manipulators", "Degrees of freedom of a rigid body in 3D",
            "Degrees of freedom of planar mechanisms", "Redundant links and higher pairs",
            "Multiple links on a joint", "Multiple joints on a link", "Counting degrees of freedom intuitively",
            "Four-bar linkage types: revolute and prismatic", "RRRR links and nomenclature",
            "RRRR vector and trigonometric equations", "Grashof’s criterion for RRRR",
            "Four-bar mechanisms with prismatic joints: course criterion"
        },
        {
            "Tenses", "Subject–verb agreement", "Articles", "Prepositions", "Confusing words and vocabulary",
            "Professional English", "Interview communication", "Professional connections",
            "Group discussions", "Workplace communication"
        },
        {
            "Flowcharts", "Variables and data types", "Typecasting", "Input and arithmetic operators",
            "If–else", "If–else ladder", "Nested if–else", "Functions: parameters and return values",
            "Functions with if–else", "Logical operators and nested conditionals in functions",
            "Recursive thinking", "For loops", "While loops", "Nested loops",
            "Pattern printing", "Direct recursion and base cases"
        },
        {
            "Computer hardware and software", "Number systems and base conversion", "Bits, bytes and data representation",
            "Operating-system fundamentals", "Git and version control", "Computer networks",
            "Turing machine", "Shannon’s information theory", "Rosenblatt’s perceptron",
            "Minsky and Papert: AI winter", "Lamport: time, clocks and event ordering",
            "Hinton: artificial learning", "Page and Brin: Google", "Hinton: deep neural networks",
            "Attention Is All You Need", "Scaling laws", "Tokens and vocabulary",
            "Static and contextual embeddings", "Embedding length versus context length",
            "Attention and transformers", "Parameters and weights", "Pre-training and base models",
            "Fine-tuning and RLHF", "Generative versus classification AI",
            "Zero-shot and few-shot prompting", "Inference and foundation models", "LLMs and multimodal models",
            "Hallucinations and benchmarks", "Bigram models", "Training optimisation",
            "Surprise and perplexity", "Supervised, unsupervised and reinforcement learning",
            "Deep learning", "Generative AI, Stable Diffusion and AI agents"
        }
    };

    private StudySyllabus() {}
}
