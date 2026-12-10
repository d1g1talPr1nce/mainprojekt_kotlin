package cz.utb.qrguard.network

import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException

// „Zařízení není připojené“ poznáme podle TYPU výjimky, ne podle textu hlášky –
// text se liší podle verze Androidu i jazyka systému.
internal fun IOException.isNoConnection(): Boolean =
    this is UnknownHostException || this is NoRouteToHostException || this is ConnectException
