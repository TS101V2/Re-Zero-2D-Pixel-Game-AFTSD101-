package com.example.game.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object KonbiniPixelArt {

    fun generateKonbiniTileBitmap(tileType: String): ImageBitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = false }

        when (tileType) {
            "konbini_floor" -> {
                // Bright clean linoleum checkerboard with glossy shine
                paint.color = android.graphics.Color.rgb(235, 240, 245)
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.color = android.graphics.Color.rgb(215, 225, 235)
                canvas.drawRect(0f, 0f, 32f, 32f, paint)
                canvas.drawRect(32f, 32f, 64f, 64f, paint)
                // glossy highlight line
                paint.color = android.graphics.Color.rgb(255, 255, 255)
                canvas.drawRect(0f, 0f, 64f, 4f, paint)
            }
            "konbini_mat" -> {
                paint.color = android.graphics.Color.rgb(20, 40, 60)
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.color = android.graphics.Color.rgb(40, 90, 140)
                canvas.drawRect(4f, 4f, 60f, 60f, paint)
                paint.color = android.graphics.Color.rgb(240, 240, 240)
                // "WELCOME" stripe
                canvas.drawRect(12f, 28f, 52f, 36f, paint)
            }
            "konbini_wall" -> {
                paint.color = android.graphics.Color.rgb(245, 245, 250)
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                // blue accent stripe
                paint.color = android.graphics.Color.rgb(30, 120, 200)
                canvas.drawRect(0f, 20f, 64f, 28f, paint)
                paint.color = android.graphics.Color.rgb(200, 50, 50)
                canvas.drawRect(0f, 28f, 64f, 32f, paint)
            }
            "konbini_asphalt" -> {
                // Late night wet Tokyo asphalt
                paint.color = android.graphics.Color.rgb(25, 28, 35)
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.color = android.graphics.Color.rgb(40, 45, 55)
                canvas.drawRect(8f, 12f, 24f, 20f, paint)
                canvas.drawRect(40f, 44f, 56f, 52f, paint)
                // puddle reflection
                paint.color = android.graphics.Color.rgb(70, 90, 120)
                canvas.drawOval(16f, 24f, 48f, 40f, paint)
            }
            "konbini_crosswalk" -> {
                paint.color = android.graphics.Color.rgb(25, 28, 35)
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.color = android.graphics.Color.rgb(240, 240, 245)
                canvas.drawRect(8f, 0f, 56f, size.toFloat(), paint)
            }
            else -> {
                // sidewalk concrete
                paint.color = android.graphics.Color.rgb(150, 155, 160)
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.color = android.graphics.Color.rgb(130, 135, 140)
                canvas.drawRect(0f, 0f, 64f, 4f, paint)
                canvas.drawRect(0f, 0f, 4f, 64f, paint)
            }
        }

        return bmp.asImageBitmap()
    }

    fun generateKonbiniPropBitmap(propType: String): ImageBitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = false }

        when (propType) {
            "KONBINI_SHELF_SNACKS" -> {
                // Metal rack with colorful snack bags
                paint.color = android.graphics.Color.rgb(180, 190, 200)
                canvas.drawRect(8f, 4f, 56f, 60f, paint)
                paint.color = android.graphics.Color.rgb(220, 100, 40) // corn chips bag
                canvas.drawRect(12f, 10f, 28f, 28f, paint)
                paint.color = android.graphics.Color.rgb(40, 160, 80) // green tea snack
                canvas.drawRect(34f, 10f, 52f, 28f, paint)
                paint.color = android.graphics.Color.rgb(220, 200, 40) // curry chips
                canvas.drawRect(12f, 34f, 28f, 52f, paint)
                paint.color = android.graphics.Color.rgb(200, 40, 120) // sweet biscuit
                canvas.drawRect(34f, 34f, 52f, 52f, paint)
            }
            "KONBINI_SHELF_RAMEN" -> {
                // Cup ramen shelves
                paint.color = android.graphics.Color.rgb(190, 190, 190)
                canvas.drawRect(6f, 4f, 58f, 60f, paint)
                paint.color = android.graphics.Color.rgb(220, 40, 40) // red cup ramen
                canvas.drawCircle(20f, 18f, 10f, paint)
                paint.color = android.graphics.Color.rgb(240, 180, 20) // yellow cup
                canvas.drawCircle(44f, 18f, 10f, paint)
                paint.color = android.graphics.Color.rgb(40, 120, 220) // blue cup
                canvas.drawCircle(20f, 44f, 10f, paint)
                paint.color = android.graphics.Color.rgb(255, 255, 255) // white bowl
                canvas.drawCircle(44f, 44f, 10f, paint)
            }
            "KONBINI_FRIDGE_DRINKS" -> {
                // Glowing drink cooler glass door
                paint.color = android.graphics.Color.rgb(40, 70, 100)
                canvas.drawRect(4f, 2f, 60f, 62f, paint)
                paint.color = android.graphics.Color.rgb(180, 220, 255) // glowing inside
                canvas.drawRect(8f, 6f, 56f, 58f, paint)
                // bottles inside
                paint.color = android.graphics.Color.rgb(40, 160, 100)
                canvas.drawRect(14f, 12f, 22f, 30f, paint)
                paint.color = android.graphics.Color.rgb(220, 80, 40)
                canvas.drawRect(28f, 12f, 36f, 30f, paint)
                paint.color = android.graphics.Color.rgb(40, 100, 220)
                canvas.drawRect(42f, 12f, 50f, 30f, paint)
                // glass reflection diagonal
                paint.color = android.graphics.Color.argb(100, 255, 255, 255)
                canvas.drawRect(8f, 6f, 24f, 58f, paint)
            }
            "KONBINI_MAGAZINE_RACK" -> {
                paint.color = android.graphics.Color.rgb(140, 100, 70)
                canvas.drawRect(10f, 8f, 54f, 56f, paint)
                paint.color = android.graphics.Color.rgb(240, 50, 50)
                canvas.drawRect(14f, 12f, 30f, 32f, paint)
                paint.color = android.graphics.Color.rgb(50, 150, 240)
                canvas.drawRect(34f, 12f, 50f, 32f, paint)
            }
            "KONBINI_COUNTER" -> {
                paint.color = android.graphics.Color.rgb(80, 90, 100)
                canvas.drawRect(4f, 16f, 60f, 56f, paint)
                // wood top counter
                paint.color = android.graphics.Color.rgb(210, 170, 120)
                canvas.drawRect(2f, 12f, 62f, 20f, paint)
                // cash register
                paint.color = android.graphics.Color.rgb(50, 50, 55)
                canvas.drawRect(22f, 4f, 42f, 16f, paint)
                // nikuman steamer
                paint.color = android.graphics.Color.rgb(240, 240, 240)
                canvas.drawCircle(12f, 8f, 6f, paint)
            }
            "KONBINI_SLIDING_DOOR" -> {
                paint.color = android.graphics.Color.rgb(100, 180, 240)
                canvas.drawRect(0f, 0f, 64f, 64f, paint)
                paint.color = android.graphics.Color.rgb(60, 120, 180)
                canvas.drawRect(0f, 0f, 4f, 64f, paint)
                canvas.drawRect(60f, 0f, 64f, 64f, paint)
            }
            "KONBINI_MARQUEE_SIGN" -> {
                paint.color = android.graphics.Color.rgb(30, 180, 80) // green stripe
                canvas.drawRect(0f, 0f, 64f, 22f, paint)
                paint.color = android.graphics.Color.rgb(240, 120, 20) // orange stripe
                canvas.drawRect(0f, 22f, 64f, 44f, paint)
                paint.color = android.graphics.Color.rgb(255, 255, 255) // white stripe
                canvas.drawRect(0f, 44f, 64f, 64f, paint)
            }
            "KONBINI_VENDING_MACHINE" -> {
                paint.color = android.graphics.Color.rgb(220, 50, 50)
                canvas.drawRect(10f, 2f, 54f, 62f, paint)
                // glowing display window
                paint.color = android.graphics.Color.rgb(255, 240, 150)
                canvas.drawRect(14f, 8f, 50f, 36f, paint)
                // button slot
                paint.color = android.graphics.Color.rgb(30, 30, 30)
                canvas.drawRect(20f, 46f, 44f, 56f, paint)
            }
            "KONBINI_STREET_LAMP" -> {
                paint.color = android.graphics.Color.rgb(50, 55, 65)
                canvas.drawRect(28f, 4f, 36f, 60f, paint)
                // glowing lamp bulb
                paint.color = android.graphics.Color.rgb(255, 250, 200)
                canvas.drawCircle(32f, 12f, 10f, paint)
            }
            "KONBINI_GROCERY_BAG" -> {
                paint.color = android.graphics.Color.rgb(245, 245, 245) // white convenience plastic bag
                canvas.drawRect(18f, 24f, 46f, 56f, paint)
                paint.color = android.graphics.Color.rgb(200, 200, 200)
                canvas.drawRect(26f, 16f, 38f, 26f, paint) // handles
            }
            else -> {
                paint.color = android.graphics.Color.rgb(100, 100, 100)
                canvas.drawRect(12f, 12f, 52f, 52f, paint)
            }
        }

        return bmp.asImageBitmap()
    }
}
