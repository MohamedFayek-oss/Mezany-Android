package com.example.mezany

import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/** Validate GTIN / EAN / UPC checksum before suggesting an OCR result. */
internal fun validProductBarcode(raw:String):Boolean {
    if(raw.length !in setOf(8,12,13,14) || raw.any{it !in '0'..'9'})return false
    val digits=raw.map{it-'0'}
    val check=digits.last()
    val total=digits.dropLast(1).asReversed().mapIndexed{i,n->
        n*(if(i%2==0)3 else 1)
    }.sum()
    return (10-total%10)%10==check
}

private suspend fun readBarcodeFromPhoto(
    context:android.content.Context,uri:Uri
):String? {
    val bitmap=withContext(Dispatchers.IO) {
        ImageDecoder.decodeBitmap(
            ImageDecoder.createSource(context.contentResolver,uri)
        ) { decoder,info,_ ->
            val max=maxOf(info.size.width,info.size.height)
            decoder.setTargetSampleSize(maxOf(1,(max+1799)/1800))
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val settings=BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_UPC_E,
            Barcode.FORMAT_ITF,
            Barcode.FORMAT_CODE_128
        ).build()
    val scanner=BarcodeScanning.getClient(settings)
    try {
        val found=suspendCoroutine<List<Barcode>> { cont ->
            scanner.process(InputImage.fromBitmap(bitmap,0))
                .addOnSuccessListener{cont.resume(it)}
                .addOnFailureListener{cont.resumeWithException(it)}
        }
        return found.mapNotNull{it.rawValue?.trim()}
            .firstOrNull(::validProductBarcode)
    }finally{scanner.close()}
}

@Composable
internal fun BarcodePhotoScan(onDetected:(String)->Unit) {
    val ctx=LocalContext.current
    var uri by remember {mutableStateOf<Uri?>(null)}
    var loading by remember {mutableStateOf(false)}
    var status by remember {mutableStateOf<String?>(null)}
    val picker=rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ){value-> if(value!=null) {uri=value;status=null}}
    LaunchedEffect(uri) {
        val photo=uri?:return@LaunchedEffect
        loading=true
        try {
            val scanned=readBarcodeFromPhoto(ctx,photo)
            if(scanned!=null) {
                status="تم التعرف على الباركود: $scanned — راجعه قبل البحث أونلاين."
                onDetected(scanned)
            }else status="لم نكتشف باركودًا صالحًا في الصورة. يمكنك كتابة الرقم يدويًا."
        }catch(e:Exception){
            status="تعذرت قراءة صورة الباركود. جرّب صورة أوضح."
        }finally{loading=false;uri=null}
    }
    OutlinedButton(
        onClick={picker.launch(PickVisualMediaRequest(
            ActivityResultContracts.PickVisualMedia.ImageOnly))},
        enabled=!loading,modifier=Modifier.fillMaxWidth()
    ) {Text("قراءة باركود من صورة")}
    if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
    status?.let{Hint(it)}
    Hint("قراءة الباركود تتم على الهاتف. لا نرسل الرقم إلى الإنترنت إلا عند الضغط على «ابحث أونلاين».")
}
