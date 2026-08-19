package com.example.breadcrumbs.data

import com.example.breadcrumbs.domain.Journey
import com.example.breadcrumbs.domain.Photo

val dummyJourneys = listOf(
    Journey(
        id = "journey_japan",
        title = "Japan Spring 2025",
        description = "Super duper fun vacation in Japan. I had so much fun i love japan.",
        dateRange = "Apr 14 - 28, 2025",
        tabs = emptyList(),
    ),
    Journey(
        id = "journey_france",
        title = "France Summer 2024",
        description = "Two weeks exploring cities and food.",
        dateRange = "Dec 3 - 12, 2024",
        tabs = emptyList(),
    ),
)

val dummyPhotos = listOf(
    Photo(
        id = "photo1",
        journeyId = "journey_france",
        imageUri = "https://plus.unsplash.com/premium_photo-1718035557075-5111d9d906d2",
        takenDate = "2024-06-02",
        latitude = 48.8584,
        longitude = 2.2945,
        isFavorite = true,
    ),
    Photo(
        id = "photo6",
        journeyId = "journey_france",
        imageUri = "https://images.unsplash.com/photo-1471623432079-b009d30b6729",
        takenDate = "2024-06-03",
        latitude = 48.8738,
        longitude = 2.2950,
    ),
    Photo(
        id = "photo2",
        journeyId = "journey_france",
        imageUri = "https://images.unsplash.com/photo-1473951574080-01fe45ec8643",
        takenDate = "2024-06-05",
        latitude = 43.6961,
        longitude = 7.2664,
    ),
    Photo(
        id = "photo3",
        journeyId = "journey_france",
        imageUri = "https://images.unsplash.com/photo-1499856871958-5b9627545d1a",
        takenDate = "2024-06-07",
        latitude = 45.7640,
        longitude = 4.8357,
        isFavorite = true,
    ),
    Photo(
        id = "photo4",
        journeyId = "journey_japan",
        imageUri = "https://images.unsplash.com/photo-1478436127897-769e1b3f0f36",
        takenDate = "2025-04-02",
        latitude = 35.6595,
        longitude = 139.7004,
    ),
    Photo(
        id = "photo9",
        journeyId = "journey_japan",
        imageUri = "https://images.unsplash.com/photo-1542051841857-5f90071e7989",
        takenDate = "2025-04-03",
        latitude = 35.6812,
        longitude = 139.7671,
        isFavorite = true,
    ),
    Photo(
        id = "photo8",
        journeyId = "journey_japan",
        imageUri = "https://images.unsplash.com/photo-1524413840807-0c3cb6fa808d",
        takenDate = "2025-04-04",
        latitude = 35.6586,
        longitude = 139.7454,
    ),
    Photo(
        id = "photo5",
        journeyId = "journey_japan",
        imageUri = "https://images.unsplash.com/photo-1545569341-9eb8b30979d9",
        takenDate = "2025-04-06",
        latitude = 34.9671,
        longitude = 135.7727,
    ),
)