package com.example.data

import com.google.firebase.Timestamp
import java.util.Date

object GuestSampleData {
    private fun minsAgo(minutes: Long): Timestamp =
        Timestamp(Date(System.currentTimeMillis() - minutes * 60_000L))

    val profile = UserProfile(
        id = "guest",
        userId = "guest",
        displayName = "Guest User",
        about = "Exploring WhatsApp locally",
        email = ""
    )

    val starterChats = listOf(
        ChatThread(
            id = "guest_maya",
            userId = "guest",
            peerName = "Maya Lin",
            peerAbout = "Online",
            chatType = ChatType.DIRECT.name,
            lastMessage = "Are we still on for ramen after the demo?",
            lastSenderName = "Maya Lin",
            unreadCount = 2L,
            pinned = true,
            muted = false,
            archived = false,
            createdAt = minsAgo(1440),
            updatedAt = minsAgo(6)
        ),
        ChatThread(
            id = "guest_design",
            userId = "guest",
            peerName = "Product Builders",
            peerAbout = "Maya, Devon, Priya, Sam, You",
            chatType = ChatType.GROUP.name,
            lastMessage = "Priya: Just pushed the updated onboarding flow!",
            lastSenderName = "Priya",
            unreadCount = 4L,
            pinned = true,
            muted = false,
            archived = false,
            createdAt = minsAgo(4320),
            updatedAt = minsAgo(24)
        ),
        ChatThread(
            id = "guest_devon",
            userId = "guest",
            peerName = "Devon Brooks",
            peerAbout = "At the studio",
            chatType = ChatType.DIRECT.name,
            lastMessage = "Sent you the playlist link for the road trip.",
            lastSenderName = "You",
            unreadCount = 0L,
            pinned = false,
            muted = false,
            archived = false,
            createdAt = minsAgo(2880),
            updatedAt = minsAgo(115)
        ),
        ChatThread(
            id = "guest_family",
            userId = "guest",
            peerName = "Family Sunday",
            peerAbout = "Mom, Dad, Elena, You",
            chatType = ChatType.GROUP.name,
            lastMessage = "Mom: Don't forget the photos from last weekend!",
            lastSenderName = "Mom",
            unreadCount = 0L,
            pinned = false,
            muted = true,
            archived = false,
            createdAt = minsAgo(10080),
            updatedAt = minsAgo(480)
        ),
        ChatThread(
            id = "guest_notes",
            userId = "guest",
            peerName = "Guest Notes (You)",
            peerAbout = "Local scratchpad in Guest Mode",
            chatType = ChatType.NOTE.name,
            lastMessage = "Sign in with Google anytime to sync chats to the cloud.",
            lastSenderName = "You",
            unreadCount = 0L,
            pinned = false,
            muted = false,
            archived = false,
            createdAt = minsAgo(60),
            updatedAt = minsAgo(60)
        )
    )

    val starterMessages: Map<String, List<ChatMessage>> = mapOf(
        "guest_maya" to listOf(
            ChatMessage(
                id = "gm1",
                userId = "guest",
                senderName = "Maya Lin",
                text = "Hey! Loved the new green theme you picked.",
                outgoing = false,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(42)
            ),
            ChatMessage(
                id = "gm2",
                userId = "guest",
                senderName = "You",
                text = "Thanks! Testing out Guest Mode before signing in.",
                outgoing = true,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(36)
            ),
            ChatMessage(
                id = "gm3",
                userId = "guest",
                senderName = "Maya Lin",
                text = "Are we still on for ramen after the demo?",
                outgoing = false,
                status = MessageStatus.DELIVERED.name,
                createdAt = minsAgo(6)
            )
        ),
        "guest_design" to listOf(
            ChatMessage(
                id = "gd1",
                userId = "guest",
                senderName = "Devon",
                text = "Login and Sign up flows both look super crisp now.",
                outgoing = false,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(65)
            ),
            ChatMessage(
                id = "gd2",
                userId = "guest",
                senderName = "Priya",
                text = "Just pushed the updated onboarding flow!",
                outgoing = false,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(24)
            )
        ),
        "guest_devon" to listOf(
            ChatMessage(
                id = "gv1",
                userId = "guest",
                senderName = "Devon Brooks",
                text = "Drop that chill lo-fi playlist when you get a sec.",
                outgoing = false,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(150)
            ),
            ChatMessage(
                id = "gv2",
                userId = "guest",
                senderName = "You",
                text = "Sent you the playlist link for the road trip.",
                outgoing = true,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(115)
            )
        ),
        "guest_family" to listOf(
            ChatMessage(
                id = "gf1",
                userId = "guest",
                senderName = "Mom",
                text = "Don't forget the photos from last weekend!",
                outgoing = false,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(480)
            )
        ),
        "guest_notes" to listOf(
            ChatMessage(
                id = "gn1",
                userId = "guest",
                senderName = "You",
                text = "Sign in with Google anytime to sync chats to the cloud.",
                outgoing = true,
                status = MessageStatus.READ.name,
                createdAt = minsAgo(60)
            )
        )
    )

    val starterStatuses = listOf(
        StatusUpdate(
            id = "gs1",
            userId = "guest",
            authorName = "Maya Lin",
            caption = "Golden hour walk by the waterfront before dinner.",
            bgColorHex = "#005C4B",
            createdAt = minsAgo(35)
        ),
        StatusUpdate(
            id = "gs2",
            userId = "guest",
            authorName = "Devon Brooks",
            caption = "Fresh espresso + clean Figma components = best Friday.",
            bgColorHex = "#1E4B6E",
            createdAt = minsAgo(180)
        ),
        StatusUpdate(
            id = "gs3",
            userId = "guest",
            authorName = "Priya Nair",
            caption = "Weekend hike planned! Drop a message if you want in.",
            bgColorHex = "#5A3E78",
            createdAt = minsAgo(320)
        )
    )

    val starterCalls = listOf(
        CallLog(
            id = "gc1",
            userId = "guest",
            peerName = "Maya Lin",
            callType = CallType.VIDEO.name,
            direction = CallDirection.OUTGOING.name,
            durationSec = 412L,
            createdAt = minsAgo(55)
        ),
        CallLog(
            id = "gc2",
            userId = "guest",
            peerName = "Devon Brooks",
            callType = CallType.VOICE.name,
            direction = CallDirection.MISSED.name,
            durationSec = 0L,
            createdAt = minsAgo(260)
        ),
        CallLog(
            id = "gc3",
            userId = "guest",
            peerName = "Family Sunday",
            callType = CallType.VIDEO.name,
            direction = CallDirection.INCOMING.name,
            durationSec = 1280L,
            createdAt = minsAgo(1440)
        )
    )

    val communities = listOf(
        CommunityGroup(
            id = "comm_builders",
            name = "Mobile Builders Hub",
            subtitle = "3 groups · Announcements, Compose UI, Launch Crew",
            membersCount = 128,
            announcement = "Friday showcase starts at 3:00 PM PT.",
            timeLabel = "10:15 AM"
        ),
        CommunityGroup(
            id = "comm_runners",
            name = "Bayfront Morning Run",
            subtitle = "2 groups · 5K Pacers, Trail Weekend",
            membersCount = 64,
            announcement = "Meeting by the ferry pier tomorrow at 7:00 AM.",
            timeLabel = "Yesterday"
        ),
        CommunityGroup(
            id = "comm_neighbors",
            name = "Oak Street Neighbors",
            subtitle = "2 groups · Local Events, Tool Share",
            membersCount = 92,
            announcement = "Street tree planting volunteer signup is live.",
            timeLabel = "Mon"
        )
    )

    val channels = listOf(
        ChannelPreview(
            id = "ch_design",
            name = "Craft & Interface",
            followersLabel = "48K followers",
            latestPost = "5 spacing refinements that make mobile chats feel effortless."
        ),
        ChannelPreview(
            id = "ch_coffee",
            name = "Third Wave Roasters",
            followersLabel = "19K followers",
            latestPost = "Spring Ethiopian single-origin pour-over guide is out."
        ),
        ChannelPreview(
            id = "ch_outdoors",
            name = "Trail Notes",
            followersLabel = "82K followers",
            latestPost = "Top coastal sunrise trails within 30 minutes of downtown."
        )
    )
}
