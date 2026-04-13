package com.example.myapplication.network

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ApiService {

    // ==== 친구 추가 ====
    data class AddFriendBody(
        val name: String,
        val avatar_uri: String? = null,
        val relation: String? = null,
        val job: String? = null,
        val call_me: String? = null,
        val tones: List<String>? = null,
        val tone_details: String? = null,
        val mbti: String? = null,
        val details: String? = null
    )
    data class AddFriendRes(
        val ok: Boolean,
        val id: Int?,
        val error: String?
    )

    // ==== 친구 삭제 ====
    data class DeleteFriendReq(val id: Int)
    data class DeleteFriendRes(val ok: Boolean, val error: String? = null)

    @POST("add_friend.php")
    fun addFriend(@Body body: AddFriendBody): Call<AddFriendRes>

    @POST("delete_friend.php")
    fun deleteFriend(@Body body: DeleteFriendReq): Call<DeleteFriendRes>
    //  ↑↑ Map 버전 말고, 요청/응답 모두 이 data class 시그니처로 고정

    // ==== 친구 목록 ====
    data class FriendDto(
        val id: Int,
        val name: String,
        val avatar_uri: String? = null,
        val relation: String? = null,
        val job: String? = null,
        val call_me: String? = null,
        @SerializedName("tones") val tones: List<String>? = null,
        val tone_details: String? = null,
        val mbti: String? = null,
        val details: String? = null,
        val created_at: String? = null
    )

    data class ListFriendsRes(
        val ok: Boolean,
        val friends: List<FriendDto>?,
        val error: String?
    )

    @GET("list_friend.php")
    fun listFriends(): Call<ListFriendsRes>

    // ==== 내 프로필 ====
    data class MyProfileBody(
        val name: String,
        val avatar_uri: String? = null
    )
    data class MyProfileRes(val ok: Boolean, val error: String?)
    data class GetProfileRes(val ok: Boolean, val profile: ProfileDto?, val error: String?)
    data class ProfileDto(val name: String?, val avatar_uri: String?, val updated_at: String?)

    @GET("get_profile.php")
    fun getMyProfile(): Call<GetProfileRes>

    @POST("save_profile.php")
    fun saveMyProfile(@Body body: MyProfileBody): Call<MyProfileRes>
}
