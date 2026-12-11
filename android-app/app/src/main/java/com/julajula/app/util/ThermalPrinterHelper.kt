package com.julajula.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class ThermalReceiptData(
    val dateMillis: Long,
    val groupName: String,
    val organizerName: String,
    val paymentNumber: Int,
    val memberName: String,
    val amount: Long
)

object ThermalPrinterHelper {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(BluetoothManager::class.java)
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<BluetoothDevice> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val adapter = getAdapter(context) ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        return adapter.bondedDevices?.toList().orEmpty()
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt50mm(
        context: Context,
        device: BluetoothDevice,
        receipt: ThermalReceiptData
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission(context)) {
            return@withContext Result.failure(Exception("Izin Bluetooth belum diberikan."))
        }
        var socket: BluetoothSocket? = null
        try {
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            getAdapter(context)?.cancelDiscovery()
            socket.connect()

            val bytes = buildEscPosBytes(receipt)
            socket.outputStream.write(bytes)
            socket.outputStream.flush()
            Thread.sleep(350)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal mencetak ke ${device.name ?: "printer"}: ${e.message}"))
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun buildEscPosBytes(receipt: ThermalReceiptData): ByteArray {
        val out = ByteArrayOutputStream()

        val init = byteArrayOf(0x1B, 0x40)
        val alignCenter = byteArrayOf(0x1B, 0x61, 0x01)
        val alignLeft = byteArrayOf(0x1B, 0x61, 0x00)
        val boldOn = byteArrayOf(0x1B, 0x45, 0x01)
        val boldOff = byteArrayOf(0x1B, 0x45, 0x00)
        val sizeBig = byteArrayOf(0x1D, 0x21, 0x11) // Tebal & Besar (2x tinggi & lebar)
        val sizeNormal = byteArrayOf(0x1D, 0x21, 0x00)

        fun writeText(text: String) {
            out.write(text.toByteArray(Charsets.UTF_8))
        }

        out.write(init)

        // Header Rata Tengah
        out.write(alignCenter)
        out.write(boldOn)
        writeText("${receipt.groupName}\n")
        out.write(boldOff)
        writeText("Penyelenggara: ${receipt.organizerName}\n")
        writeText("----------------------------\n")

        // PEMBAYARAN KE-X (Teks Tebal dan Besar)
        out.write(boldOn)
        out.write(sizeBig)
        writeText("PEMBAYARAN\n")
        writeText("KE-${receipt.paymentNumber}\n")
        out.write(sizeNormal)
        out.write(boldOff)

        writeText("----------------------------\n")

        // Detail Rata Kiri (Pas untuk kertas 50mm)
        out.write(alignLeft)
        writeText("Tanggal : ${Formatters.formatShortDate(receipt.dateMillis)}\n")
        writeText("Anggota : ${receipt.memberName}\n")
        writeText("Nominal : ${Formatters.formatRupiah(receipt.amount)}\n")

        out.write(alignCenter)
        writeText("----------------------------\n")
        out.write(boldOn)
        writeText("TERIMA KASIH\n")
        out.write(boldOff)
        writeText("\n\n\n\n")

        return out.toByteArray()
    }
}
