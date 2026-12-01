package com.toolcute.swemory.data

/**
 * A quiet little dictionary of kind words. One of them becomes the user ID
 * on the very first launch and never changes afterwards.
 */
object IdWords {
    val all: List<String> = listOf(
        "Cute", "Sweet", "Kind", "Beautiful", "Reliable", "Cosy", "Cozy", "Gentle", "Warm", "Soft",
        "Bright", "Sunny", "Golden", "Honey", "Amber", "Peach", "Blossom", "Bloom", "Breeze", "Cloud",
        "Dew", "Dawn", "Dusk", "Star", "Moon", "Luna", "Nova", "Aurora", "Comet", "Orbit",
        "Pixel", "Pebble", "Puddle", "Cuddle", "Snuggle", "Whisker", "Purr", "Meow", "Woof", "Bunny",
        "Kitty", "Puppy", "Kitten", "Cub", "Fawn", "Dove", "Robin", "Sparrow", "Finch", "Wren",
        "Lark", "Swan", "Otter", "Seal", "Panda", "Koala", "Fox", "Deer", "Hedgehog", "Wish",
        "Dream", "Hope", "Joy", "Glee", "Cheer", "Smile", "Laugh", "Giggle", "Twinkle", "Sparkle",
        "Shine", "Glow", "Glimmer", "Gleam", "Shimmer", "Radiant", "Serene", "Calm", "Quiet", "Hush",
        "Mellow", "Tender", "Lovely", "Lovable", "Adorable", "Darling", "Dear", "Precious", "Cherished", "Treasured",
        "Silver", "Pearl", "Opal", "Jade", "Ruby", "Topaz", "Coral", "Mint", "Sage", "Clover",
        "Fern", "Willow", "Maple", "Cedar", "Birch", "Hazel", "Daisy", "Lily", "Rose", "Tulip",
        "Poppy", "Violet", "Iris", "Lotus", "Jasmine", "Lavender", "Camellia", "Magnolia", "Marigold", "Sunflower",
        "Bluebell", "Buttercup", "Dandelion", "Snowdrop", "Petal", "Leaf", "Sprout", "Seed", "Root", "Moss",
        "Meadow", "Prairie", "Valley", "River", "Brook", "Stream", "Lake", "Pond", "Ocean", "Wave",
        "Tide", "Shell", "Sand", "Shore", "Coast", "Island", "Harbor", "Lighthouse", "Compass", "Map",
        "Trail", "Path", "Road", "Journey", "Wander", "Roam", "Drift", "Float", "Glide", "Soar",
        "Fly", "Leap", "Hop", "Skip", "Dance", "Hum", "Sing", "Song", "Melody", "Rhythm",
        "Chime", "Bell", "Echo", "Whisper", "Murmur", "Rustle", "Home", "Hearth", "Nest", "Nook",
        "Corner", "Cabin", "Cottage", "Attic", "Porch", "Garden", "Patio", "Window", "Lantern", "Candle",
        "Ember", "Flame", "Spark", "Bonfire", "Kettle", "Teacup", "Cocoa", "Latte", "Mocha", "Honeycomb",
        "Biscuit", "Cookie", "Muffin", "Waffle", "Pancake", "Pudding", "Caramel", "Vanilla", "Cinnamon", "Nutmeg",
        "Ginger", "Clove", "Saffron", "Sugar", "Cream", "Butter", "Jam", "Berry", "Cherry", "Plum",
        "Apricot", "Fig", "Date", "Grape", "Lemon", "Lime", "Orange", "Tangerine", "Clementine", "Papaya",
        "Mango", "Guava", "Melon", "Kiwi", "Pear", "Apple", "Quince", "Almond", "Cashew", "Pecan",
        "Walnut", "Chestnut", "Acorn", "Pinecone", "Feather", "Fluff", "Puff", "Cloudlet", "Snowflake", "Frost",
        "Icicle", "Glacier", "Crystal", "Prism", "Rainbow", "Halo", "Aura", "Bliss", "Delight", "Pleasure",
        "Comfort", "Haven", "Safe", "Secure", "Steady", "Sturdy", "Trusty", "Loyal", "True", "Brave",
        "Bold", "Clever", "Wise", "Witty", "Merry", "Jolly", "Happy", "Blessed", "Grateful", "Thankful",
        "Patient", "Humble", "Honest", "Noble", "Graceful", "Elegant", "Dainty", "Petite", "Tiny", "Little",
        "Mini", "Pocket", "Button", "Ribbon", "Lace", "Velvet", "Silk", "Satin", "Wool", "Linen",
    )

    init {
        require(all.size == 300) { "The ID dictionary must contain exactly 300 words" }
        require(all.distinct().size == all.size) { "The ID dictionary must not contain duplicates" }
    }
}
