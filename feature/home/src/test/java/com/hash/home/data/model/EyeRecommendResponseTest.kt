package com.hash.home.data.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EyeRecommendResponseTest {

    @Test
    fun `推荐响应应保留嵌套集合和直接视频字段`() {
        val response = Gson().fromJson(
            """
            {
              "itemList": [
                {
                  "type": "squareCardCollection",
                  "data": {
                    "dataType": "ItemCollection",
                    "header": {"title": "开眼编辑精选", "labelList": null},
                    "itemList": [
                      {
                        "type": "followCard",
                        "data": {
                          "content": {
                            "type": "video",
                            "data": {
                              "id": 315165,
                              "title": "无限乐趣",
                              "duration": 60,
                              "playUrl": "https://example.com/315165.mp4",
                              "cover": {"feed": "https://example.com/315165.jpg"},
                              "author": {"id": 2161, "name": "全球创意视频精选"},
                              "playInfo": [{"name": "高清", "type": "high", "url": "https://example.com/high.mp4"}]
                            }
                          }
                        }
                      }
                    ]
                  }
                },
                {
                  "type": "videoSmallCard",
                  "data": {"id": 7636, "title": "混合现实", "duration": 120}
                }
              ],
              "count": 2,
              "nextPageUrl": "https://example.com/page=1"
            }
            """.trimIndent(),
            EyeRecommendResponse::class.java,
        )

        assertEquals(2, response.itemList.size)
        assertEquals("开眼编辑精选", response.itemList.first().data.header?.title)
        assertNull(response.itemList.first().data.header?.labelList)
        val nestedVideo = response.itemList.first().data.itemList.single().data.content?.data
        assertEquals(315165L, nestedVideo?.id)
        assertEquals("https://example.com/315165.mp4", nestedVideo?.playUrl)
        assertEquals("全球创意视频精选", nestedVideo?.author?.name)
        assertEquals("high", nestedVideo?.playInfo?.single()?.type)
        assertEquals(7636L, response.itemList.last().data.id)
        assertEquals("https://example.com/page=1", response.nextPageUrl)
    }
}
