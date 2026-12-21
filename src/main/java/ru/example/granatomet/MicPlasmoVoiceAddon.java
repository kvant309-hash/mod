package ru.example.granatomet;
import su.plo.voice.api.addon.AddonInitializer;
import su.plo.voice.api.addon.AddonLoaderScope;
import su.plo.voice.api.addon.InjectPlasmoVoice;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.client.PlasmoVoiceClient;
import su.plo.voice.api.client.event.audio.capture.AudioCaptureEvent;
import su.plo.voice.api.event.EventSubscribe;
/** Client-side bridge: samples the actual microphone input captured by Plasmo Voice. */
@Addon(id="granatomet-mic",name="Granatomet Microphone",version="1.0.0",authors={"Granatomet"},scope=AddonLoaderScope.CLIENT)
public final class MicPlasmoVoiceAddon implements AddonInitializer {
 @InjectPlasmoVoice private PlasmoVoiceClient voiceClient;
 @Override public void onAddonInitialize(){voiceClient.getEventBus().register(this,this);}
 @Override public void onAddonShutdown(){if(voiceClient!=null)voiceClient.getEventBus().unregister(this);MicClientEvents.setMicLevel(0.0F);}
 @EventSubscribe public void onAudioCapture(AudioCaptureEvent event){
  short[] samples=event.getSamples();if(samples.length==0){MicClientEvents.setMicLevel(0.0F);return;}
  double sum=0.0D;for(short sample:samples){double n=sample/32768.0D;sum+=n*n;}
  double rms=Math.sqrt(sum/samples.length);
  float level=(float)Math.max(0.0D,Math.min(1.0D,(rms-0.006D)/0.194D));
  MicClientEvents.setMicLevel(level);
 }
}
