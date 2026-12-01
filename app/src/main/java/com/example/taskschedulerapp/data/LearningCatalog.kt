package com.example.taskschedulerapp.data

data class LearningTopic(
    val id: String,
    val category: String,
    val patternName: String
)

object LearningCatalog {
    val dsaTopics: List<LearningTopic> = listOf(
        // Linear
        LearningTopic("arr-two-pointers", "Linear · Array", "Two Pointers"),
        LearningTopic("arr-sliding-window", "Linear · Array", "Sliding Window"),
        LearningTopic("arr-prefix-sum", "Linear · Array", "Prefix Sum"),
        LearningTopic("arr-kadane", "Linear · Array", "Kadane's Algorithm"),
        LearningTopic("arr-binary-search", "Linear · Array", "Binary Search"),
        LearningTopic("arr-dutch-flag", "Linear · Array", "Dutch National Flag"),
        LearningTopic("arr-sorting", "Linear · Array", "Sorting Patterns"),
        LearningTopic("ll-fast-slow", "Linear · Linked List", "Fast & Slow Pointers"),
        LearningTopic("ll-reverse", "Linear · Linked List", "Reverse In-Place"),
        LearningTopic("ll-merge", "Linear · Linked List", "Merge Two Lists"),
        LearningTopic("ll-dummy", "Linear · Linked List", "Dummy Head"),
        LearningTopic("st-monotonic", "Linear · Stack", "Monotonic Stack"),
        LearningTopic("st-nge", "Linear · Stack", "Next Greater Element"),
        LearningTopic("st-valid-paren", "Linear · Stack", "Valid Parentheses"),
        LearningTopic("q-bfs", "Linear · Queue", "BFS with Queue"),
        LearningTopic("q-deque", "Linear · Deque", "Sliding Window Maximum"),
        LearningTopic("ht-two-sum", "Linear · Hash Table", "Two Sum / Frequency Map"),
        LearningTopic("ht-anagram", "Linear · Hash Table", "Anagram / Grouping"),
        // Non-linear
        LearningTopic("tree-dfs", "Non-Linear · Tree", "DFS (Pre/In/Post)"),
        LearningTopic("tree-bfs", "Non-Linear · Tree", "Level Order BFS"),
        LearningTopic("tree-bst", "Non-Linear · BST", "BST Search / Insert"),
        LearningTopic("tree-lca", "Non-Linear · Tree", "Lowest Common Ancestor"),
        LearningTopic("heap-topk", "Non-Linear · Heap", "Top K / Kth Element"),
        LearningTopic("heap-dijkstra", "Non-Linear · Heap", "Dijkstra with Heap"),
        LearningTopic("graph-bfs-dfs", "Non-Linear · Graph", "BFS & DFS"),
        LearningTopic("graph-topo", "Non-Linear · Graph", "Topological Sort"),
        LearningTopic("graph-union", "Non-Linear · Graph", "Union-Find"),
        LearningTopic("graph-cycle", "Non-Linear · Graph", "Cycle Detection"),
        LearningTopic("trie-prefix", "Non-Linear · Trie", "Prefix Search"),
        // Patterns
        LearningTopic("pat-recursion", "Patterns", "Recursion & Backtracking"),
        LearningTopic("pat-dp", "Patterns", "Dynamic Programming"),
        LearningTopic("pat-greedy", "Patterns", "Greedy"),
        LearningTopic("pat-divide", "Patterns", "Divide & Conquer"),
        LearningTopic("pat-bit", "Patterns", "Bit Manipulation")
    )

    val systemDesignTopics: List<LearningTopic> = listOf(
        LearningTopic("sd-scalability", "System Design", "Scalability & Bottlenecks"),
        LearningTopic("sd-load-balancer", "System Design", "Load Balancing"),
        LearningTopic("sd-caching", "System Design", "Caching (CDN / Redis)"),
        LearningTopic("sd-sql-nosql", "System Design", "SQL vs NoSQL"),
        LearningTopic("sd-sharding", "System Design", "Sharding & Partitioning"),
        LearningTopic("sd-replication", "System Design", "Replication"),
        LearningTopic("sd-cap", "System Design", "CAP Theorem"),
        LearningTopic("sd-consistency", "System Design", "Consistency Models"),
        LearningTopic("sd-queues", "System Design", "Message Queues"),
        LearningTopic("sd-microservices", "System Design", "Microservices"),
        LearningTopic("sd-gateway", "System Design", "API Gateway"),
        LearningTopic("sd-rate-limit", "System Design", "Rate Limiting"),
        LearningTopic("sd-circuit", "System Design", "Circuit Breaker"),
        LearningTopic("sd-auth", "System Design", "AuthN / AuthZ"),
        LearningTopic("sd-observe", "System Design", "Logging & Observability")
    )

    val all: List<LearningTopic> = dsaTopics + systemDesignTopics
}
