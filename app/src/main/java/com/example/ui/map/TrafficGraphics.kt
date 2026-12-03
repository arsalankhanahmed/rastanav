package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.model.DriverVehicleType
import com.example.model.TrafficEntityType
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import kotlin.math.sin

object TrafficGraphics {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    private val carColors = intArrayOf(
        Color.parseColor("#E2E8F0"),
        Color.parseColor("#0284C7"),
        Color.parseColor("#DC2626"),
        Color.parseColor("#475569")
    )

    private val miniBusColors = intArrayOf(
        Color.parseColor("#EC4899"),
        Color.parseColor("#F59E0B"),
        Color.parseColor("#0EA5E9"),
        Color.parseColor("#10B981")
    )

    private val pedestrianShirtColors = intArrayOf(
        Color.parseColor("#16A34A"),
        Color.parseColor("#2563EB"),
        Color.parseColor("#EA580C"),
        Color.parseColor("#9333EA")
    )

    private val descriptorCache = mutableMapOf<String, BitmapDescriptor>()

    fun getGoogleMarkerDescriptor(
        type: TrafficEntityType,
        colorVariant: Int,
        scalePx: Int = 72
    ): BitmapDescriptor {
        val key = "${type.name}_$colorVariant"
        descriptorCache[key]?.let { return it }
        val bmp = Bitmap.createBitmap(scalePx, scalePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.save()
        canvas.translate(scalePx / 2f, scalePx / 2f)
        drawEntityOnNativeCanvas(
            canvas = canvas,
            type = type,
            colorVariant = colorVariant,
            animPhase = 0f,
            scale = scalePx / 56f
        )
        canvas.restore()
        val descriptor = BitmapDescriptorFactory.fromBitmap(bmp)
        descriptorCache[key] = descriptor
        return descriptor
    }

    fun getDriverBitmapDescriptor(vehicleType: DriverVehicleType, scalePx: Int = 96): BitmapDescriptor {
        val key = "DRIVER_${vehicleType.name}"
        descriptorCache[key]?.let { return it }
        val bmp = Bitmap.createBitmap(scalePx, scalePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.save()
        canvas.translate(scalePx / 2f, scalePx / 2f)
        drawDriverPuckOnNativeCanvas(canvas, vehicleType, scalePx / 64f)
        canvas.restore()
        val descriptor = BitmapDescriptorFactory.fromBitmap(bmp)
        descriptorCache[key] = descriptor
        return descriptor
    }

    /**
     * Draws a road entity centered at (0, 0) pointing UP (North / -Y axis) on an Android native Canvas.
     */
    fun drawEntityOnNativeCanvas(
        canvas: Canvas,
        type: TrafficEntityType,
        colorVariant: Int,
        animPhase: Float,
        scale: Float = 1f
    ) {
        canvas.save()
        canvas.scale(scale, scale)

        when (type) {
            TrafficEntityType.CAR -> drawCar(canvas, carColors[colorVariant % carColors.size])
            TrafficEntityType.TRUCK -> drawTruck(canvas)
            TrafficEntityType.BIKE -> drawBike(canvas)
            TrafficEntityType.CHINGCHI -> drawChingchi(canvas)
            TrafficEntityType.DONKEY_CART -> drawDonkeyCart(canvas, animPhase)
            TrafficEntityType.BIKE_CARGO -> drawBikeCargo(canvas)
            TrafficEntityType.MINI_BUS -> drawMiniBus(canvas, miniBusColors[colorVariant % miniBusColors.size])
            TrafficEntityType.BUS -> drawBus(canvas)
            TrafficEntityType.PEDESTRIAN -> drawPedestrian(
                canvas,
                pedestrianShirtColors[colorVariant % pedestrianShirtColors.size],
                animPhase
            )
        }

        canvas.restore()
    }

    fun drawDriverPuckOnNativeCanvas(
        canvas: Canvas,
        vehicleType: DriverVehicleType,
        scale: Float = 1f
    ) {
        canvas.save()
        canvas.scale(scale, scale)

        // Outer navigation halo
        fillPaint.color = Color.argb(65, 0, 191, 165)
        canvas.drawCircle(0f, 0f, 26f, fillPaint)

        fillPaint.color = Color.WHITE
        canvas.drawCircle(0f, 0f, 18f, fillPaint)

        fillPaint.color = Color.parseColor("#00A896")
        canvas.drawCircle(0f, 0f, 15f, fillPaint)

        // Crisp forward chevron / vehicle indicator
        val chevron = Path().apply {
            moveTo(0f, -11f)
            lineTo(8f, 7f)
            lineTo(0f, 3f)
            lineTo(-8f, 7f)
            close()
        }
        fillPaint.color = Color.WHITE
        canvas.drawPath(chevron, fillPaint)

        if (vehicleType == DriverVehicleType.CHINGCHI) {
            fillPaint.color = Color.parseColor("#FACC15")
            canvas.drawCircle(0f, 10f, 2.5f, fillPaint)
        } else if (vehicleType == DriverVehicleType.BIKE) {
            strokePaint.color = Color.parseColor("#CCFBF1")
            strokePaint.strokeWidth = 1.6f
            canvas.drawCircle(0f, 0f, 13f, strokePaint)
        }

        canvas.restore()
    }

    private fun drawShadow(canvas: Canvas, w: Float, h: Float, r: Float = 4f) {
        fillPaint.color = Color.argb(70, 15, 23, 42)
        canvas.drawRoundRect(RectF(-w / 2f + 1.5f, -h / 2f + 2f, w / 2f + 1.5f, h / 2f + 2f), r, r, fillPaint)
    }

    private fun drawCar(canvas: Canvas, bodyColor: Int) {
        drawShadow(canvas, 13f, 24f, 4f)
        fillPaint.color = bodyColor
        canvas.drawRoundRect(RectF(-6.5f, -12f, 6.5f, 12f), 3.5f, 3.5f, fillPaint)

        strokePaint.color = Color.parseColor("#0F172A")
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(RectF(-6.5f, -12f, 6.5f, 12f), 3.5f, 3.5f, strokePaint)

        // Windshield & rear glass
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(RectF(-4.8f, -6.5f, 4.8f, -1.5f), 1.5f, 1.5f, fillPaint)
        canvas.drawRoundRect(RectF(-4.5f, 4.5f, 4.5f, 8.5f), 1.2f, 1.2f, fillPaint)

        // Headlights
        fillPaint.color = Color.parseColor("#FEF08A")
        canvas.drawCircle(-4f, -11f, 1.4f, fillPaint)
        canvas.drawCircle(4f, -11f, 1.4f, fillPaint)
    }

    private fun drawTruck(canvas: Canvas) {
        drawShadow(canvas, 17f, 36f, 3f)
        // Rear cargo container with Pakistani truck art vibrant stripes
        fillPaint.color = Color.parseColor("#EA580C")
        canvas.drawRoundRect(RectF(-8.5f, -5f, 8.5f, 17f), 2f, 2f, fillPaint)
        fillPaint.color = Color.parseColor("#FACC15")
        canvas.drawRect(-7f, -2f, 7f, 1.5f, fillPaint)
        fillPaint.color = Color.parseColor("#10B981")
        canvas.drawRect(-7f, 11f, 7f, 14.5f, fillPaint)

        // Front decorated cab
        fillPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawRoundRect(RectF(-7.5f, -17f, 7.5f, -5.5f), 2.5f, 2.5f, fillPaint)
        fillPaint.color = Color.parseColor("#0F172A")
        canvas.drawRect(-6f, -14.5f, 6f, -10.5f, fillPaint)

        strokePaint.color = Color.parseColor("#0F172A")
        strokePaint.strokeWidth = 1.3f
        canvas.drawRoundRect(RectF(-8.5f, -5f, 8.5f, 17f), 2f, 2f, strokePaint)
        canvas.drawRoundRect(RectF(-7.5f, -17f, 7.5f, -5.5f), 2.5f, 2.5f, strokePaint)
    }

    private fun drawBike(canvas: Canvas) {
        drawShadow(canvas, 6f, 16f, 2f)
        // Bike frame
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(RectF(-2.2f, -8f, 2.2f, 8f), 2f, 2f, fillPaint)
        // Handlebar
        strokePaint.color = Color.parseColor("#475569")
        strokePaint.strokeWidth = 1.8f
        canvas.drawLine(-4.5f, -5f, 4.5f, -5f, strokePaint)
        // Rider jacket & helmet
        fillPaint.color = Color.parseColor("#7C3AED")
        canvas.drawCircle(0f, 0.5f, 3.6f, fillPaint)
        fillPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawCircle(0f, -1.5f, 2.5f, fillPaint)
        // Headlight
        fillPaint.color = Color.parseColor("#FEF08A")
        canvas.drawCircle(0f, -8f, 1.3f, fillPaint)
    }

    private fun drawChingchi(canvas: Canvas) {
        drawShadow(canvas, 14f, 24f, 3f)
        // Front single-wheel + handlebar nose
        fillPaint.color = Color.parseColor("#0F172A")
        canvas.drawRoundRect(RectF(-2.5f, -12.5f, 2.5f, -7f), 1.5f, 1.5f, fillPaint)
        strokePaint.color = Color.parseColor("#0F172A")
        strokePaint.strokeWidth = 2f
        canvas.drawLine(-5f, -9f, 5f, -9f, strokePaint)

        // Bright teal & yellow canopy body (iconic Chingchi look)
        fillPaint.color = Color.parseColor("#0D9488")
        canvas.drawRoundRect(RectF(-7f, -7f, 7f, 11f), 2.5f, 2.5f, fillPaint)
        fillPaint.color = Color.parseColor("#FACC15")
        canvas.drawRoundRect(RectF(-5.5f, -5f, 5.5f, 5f), 1.5f, 1.5f, fillPaint)

        // Rear passenger bench bars
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRect(-5.5f, 6.5f, 5.5f, 9.5f, fillPaint)

        strokePaint.color = Color.parseColor("#0F172A")
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(RectF(-7f, -7f, 7f, 11f), 2.5f, 2.5f, strokePaint)
    }

    private fun drawDonkeyCart(canvas: Canvas, animPhase: Float) {
        val gaitSway = sin(animPhase) * 1.1f
        drawShadow(canvas, 14f, 28f, 2f)

        // Wooden cart bed in back
        fillPaint.color = Color.parseColor("#92400E")
        canvas.drawRect(-6.5f, 0f, 6.5f, 13f, fillPaint)
        strokePaint.color = Color.parseColor("#451A03")
        strokePaint.strokeWidth = 1.1f
        canvas.drawRect(-6.5f, 0f, 6.5f, 13f, strokePaint)
        // Wooden plank lines
        canvas.drawLine(-2.2f, 0f, -2.2f, 13f, strokePaint)
        canvas.drawLine(2.2f, 0f, 2.2f, 13f, strokePaint)

        // Two side wheels
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRect(-8.2f, 4f, -6.5f, 10f, fillPaint)
        canvas.drawRect(6.5f, 4f, 8.2f, 10f, fillPaint)

        // Shafts connecting donkey to cart
        strokePaint.color = Color.parseColor("#78350F")
        strokePaint.strokeWidth = 1.4f
        canvas.drawLine(-3f, 0f, -2.5f, -9f, strokePaint)
        canvas.drawLine(3f, 0f, 2.5f, -9f, strokePaint)

        // Donkey body + ears ahead
        fillPaint.color = Color.parseColor("#94A3B8")
        canvas.drawRoundRect(RectF(-2.8f + gaitSway * 0.4f, -12f, 2.8f + gaitSway * 0.4f, -3f), 2.5f, 2.5f, fillPaint)
        // Donkey head + long ears
        fillPaint.color = Color.parseColor("#64748B")
        canvas.drawCircle(gaitSway * 0.6f, -13.5f, 2.4f, fillPaint)
        canvas.drawLine(-1.5f + gaitSway * 0.6f, -14.5f, -2.8f + gaitSway * 0.6f, -17.5f, strokePaint)
        canvas.drawLine(1.5f + gaitSway * 0.6f, -14.5f, 2.8f + gaitSway * 0.6f, -17.5f, strokePaint)
    }

    private fun drawBikeCargo(canvas: Canvas) {
        drawShadow(canvas, 11f, 20f, 2f)
        // Front bike wheel & handlebars
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(RectF(-2f, -10f, 2f, -2f), 1.5f, 1.5f, fillPaint)
        strokePaint.color = Color.parseColor("#334155")
        strokePaint.strokeWidth = 1.8f
        canvas.drawLine(-4.5f, -7f, 4.5f, -7f, strokePaint)

        // Rider helmet
        fillPaint.color = Color.parseColor("#1D4ED8")
        canvas.drawCircle(0f, -3.5f, 2.8f, fillPaint)

        // Wide rear delivery/cargo box
        fillPaint.color = Color.parseColor("#2563EB")
        canvas.drawRoundRect(RectF(-5.8f, 0f, 5.8f, 9.5f), 2f, 2f, fillPaint)
        fillPaint.color = Color.parseColor("#FACC15")
        canvas.drawRect(-4f, 2f, 4f, 7.5f, fillPaint)
        strokePaint.color = Color.parseColor("#0F172A")
        strokePaint.strokeWidth = 1.1f
        canvas.drawRoundRect(RectF(-5.8f, 0f, 5.8f, 9.5f), 2f, 2f, strokePaint)
    }

    private fun drawMiniBus(canvas: Canvas, bodyColor: Int) {
        drawShadow(canvas, 15f, 29f, 4f)
        fillPaint.color = bodyColor
        canvas.drawRoundRect(RectF(-7.5f, -14.5f, 7.5f, 14.5f), 3.5f, 3.5f, fillPaint)
        strokePaint.color = Color.parseColor("#0F172A")
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(RectF(-7.5f, -14.5f, 7.5f, 14.5f), 3.5f, 3.5f, strokePaint)

        // Roof luggage rack & windshield
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(RectF(-5.8f, -12.5f, 5.8f, -8f), 1.5f, 1.5f, fillPaint)
        strokePaint.color = Color.parseColor("#F8FAFC")
        strokePaint.strokeWidth = 1f
        canvas.drawRect(-4.5f, -3f, 4.5f, 9f, strokePaint)
    }

    private fun drawBus(canvas: Canvas) {
        drawShadow(canvas, 17f, 40f, 4f)
        fillPaint.color = Color.parseColor("#DC2626")
        canvas.drawRoundRect(RectF(-8.5f, -20f, 8.5f, 20f), 3.5f, 3.5f, fillPaint)
        // White roof stripe
        fillPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawRoundRect(RectF(-6.2f, -13f, 6.2f, 16f), 2f, 2f, fillPaint)
        // Front panoramic windshield
        fillPaint.color = Color.parseColor("#0F172A")
        canvas.drawRect(-7f, -18.5f, 7f, -14.5f, fillPaint)
        // AC units on roof
        fillPaint.color = Color.parseColor("#CBD5E1")
        canvas.drawRect(-4.5f, -7f, 4.5f, -2f, fillPaint)
        canvas.drawRect(-4.5f, 4f, 4.5f, 9f, fillPaint)

        strokePaint.color = Color.parseColor("#0F172A")
        strokePaint.strokeWidth = 1.4f
        canvas.drawRoundRect(RectF(-8.5f, -20f, 8.5f, 20f), 3.5f, 3.5f, strokePaint)
    }

    private fun drawPedestrian(canvas: Canvas, shirtColor: Int, animPhase: Float) {
        val stride = sin(animPhase) * 2.5f
        // Walking legs (alternating stride)
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawCircle(-2f, -stride, 1.8f, fillPaint)
        canvas.drawCircle(2f, stride, 1.8f, fillPaint)

        // Shoulders
        fillPaint.color = shirtColor
        canvas.drawRoundRect(RectF(-4.5f, -2.5f, 4.5f, 2.5f), 2.2f, 2.2f, fillPaint)
        strokePaint.color = Color.WHITE
        strokePaint.strokeWidth = 1f
        canvas.drawRoundRect(RectF(-4.5f, -2.5f, 4.5f, 2.5f), 2.2f, 2.2f, strokePaint)

        // Head
        fillPaint.color = Color.parseColor("#78350F")
        canvas.drawCircle(0f, -0.5f, 2.5f, fillPaint)
    }
}
